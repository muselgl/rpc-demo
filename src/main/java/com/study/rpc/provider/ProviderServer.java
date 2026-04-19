package com.study.rpc.provider;

import com.study.rpc.codec.SSEncoder;
import com.study.rpc.compress.Compression;
import com.study.rpc.compress.CompressionManager;
import com.study.rpc.handler.HeartbeatHandler;
import com.study.rpc.handler.TrafficRecordHandler;
import com.study.rpc.limit.ConcurrencyLimiter;
import com.study.rpc.limit.Limiter;
import com.study.rpc.limit.RateLimiter;
import com.study.rpc.message.Request;
import com.study.rpc.codec.SSDecoder;
import com.study.rpc.message.Response;
import com.study.rpc.register.*;
import com.study.rpc.serialize.Serializer;
import com.study.rpc.serialize.SerializerManager;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.timeout.IdleStateHandler;
import io.netty.util.AttributeKey;
import lombok.extern.slf4j.Slf4j;

import java.util.Locale;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author liuguoliang
 */
@Slf4j
public class ProviderServer {

    private final ProviderProperties properties;
    private final ProviderRegistry registry;
    private final ServiceRegistry serviceRegistry;
    private final Limiter globalLimiter;
    private final SerializerManager serializerManager = new SerializerManager();

    private final CompressionManager compressionManager = new CompressionManager();
    private EventLoopGroup boss;
    private EventLoopGroup worker;

    private final ThreadPoolExecutor invokerExecutor;
    public ProviderServer(ProviderProperties properties) throws Exception {
        this.properties = properties;
        this.registry = new ProviderRegistry();
        this.serviceRegistry = new DefaultServiceRegistry();
        this.globalLimiter = new ConcurrencyLimiter(properties.getPreConsumerMaxRequest());
        invokerExecutor = new ThreadPoolExecutor(4,4,10,TimeUnit.SECONDS,new ArrayBlockingQueue<>(1024),
                new FastRejectPolicy());
    }

    public <I> void registry(Class<I> clazz, I serviceInstance) {
        registry.registry(clazz, serviceInstance);
    }

    public void start() {
        boss = new NioEventLoopGroup();
        worker = new NioEventLoopGroup(properties.getWorkThreadNum());
        try {
            serviceRegistry.init(properties.getConfig());
            ServerBootstrap serverBootstrap = new ServerBootstrap();
            serverBootstrap.group(boss, worker)
                    .channel(NioServerSocketChannel.class)
                    .childHandler(new ChannelInitializer<NioSocketChannel>() {
                        @Override
                        protected void initChannel(NioSocketChannel channel) throws Exception {
                            // 添加处理器
                            channel.pipeline()
                                    .addLast(new TrafficRecordHandler())
                                    .addLast(new SSDecoder())
                                    .addLast(new SSEncoder())
                                    .addLast(new IdleStateHandler(30, 5, 0, TimeUnit.SECONDS))
                                    .addLast(new HeartbeatHandler())
                                    .addLast(new LimiterHandler())
                                    .addLast(new ProviderHandler());
                        }
                    });
            serverBootstrap.bind(properties.getPort()).sync();
            //将注册表里面的服务实例
            registry.allServiceName().stream().map(this::buildMetadata).forEach(serviceRegistry::registryService);
        } catch (Exception e) {
            throw new RuntimeException("服务启动失败");
        }
    }

    private ServiceMetadata buildMetadata(String serviceName) {
        ServiceMetadata metadata = new ServiceMetadata();
        metadata.setServiceName(serviceName);
        metadata.setPort(properties.getPort());
        metadata.setHost(properties.getHost());
        return metadata;
    }

    public void stop() {
        if (boss != null) {
            boss.shutdownGracefully();
        }
        if (worker != null) {
            worker.shutdownGracefully();
        }
    }

    class ProviderHandler extends SimpleChannelInboundHandler<Request> {
        @Override
        protected void channelRead0(ChannelHandlerContext ctx, Request request) throws Exception {
            ProviderRegistry.Invocation<?> invocation = registry.findService(request.getServiceName());
            if (invocation == null){
                Response failResp = Response.fail(String.format("%s 没有对应的处理服务",request.getServiceName()),request.getRequestId());
                ctx.writeAndFlush(failResp);
                return;
            }
            invokerExecutor.execute(new InvokeTask(invocation,request,ctx));
        }

        @Override
        public void channelActive(ChannelHandlerContext ctx) throws Exception {
            log.info("地址{}连接了", ctx.channel().remoteAddress());
            ctx.channel().attr(SSEncoder.SERIALIZE_KEY).set(properties.getSerializer());
            ctx.channel().attr(SSEncoder.SERIALIZER_MANAGER_KEY).set(serializerManager);

            ctx.channel().attr(SSEncoder.COMPRESSION_KEY).set(properties.getCompress());
            ctx.channel().attr(SSEncoder.COMPRESSION_MANAGER_KEY).set(compressionManager);
            ctx.fireChannelActive();
        }

        @Override
        public void channelInactive(ChannelHandlerContext ctx) throws Exception {
            log.info("地址{}断开连接了", ctx.channel().remoteAddress());
            ctx.fireChannelInactive();
        }

        @Override
        public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
            log.error("发生了异常", cause);
            ctx.channel().close();
        }
    }

    private record InvokeTask(ProviderRegistry.Invocation<?> invocation, Request request,
                              ChannelHandlerContext ctx) implements Runnable {

        @Override
            public void run() {
                EventLoop eventLoop = ctx.channel().eventLoop();
                try {
                    Object result = invocation.invoke(request.getMethodName(), request.getParamsName(), request.getParams());
                    log.info("{}的{}函数被调用了,结果是:{}", request.getServiceName(), request.getMethodName(), result);
                    // 构造响应，携带请求ID
                    Response response = Response.success(result, request.getRequestId());
                    eventLoop.execute(() -> ctx.writeAndFlush(response));
                } catch (Exception e) {
                    log.error("获取方法异常");
                    eventLoop.execute(() -> ctx.writeAndFlush(Response.fail(e.getMessage(), request.getRequestId())));
                }
            }
        }

    private static class FastRejectPolicy implements RejectedExecutionHandler {

        @Override
        public void rejectedExecution(Runnable task, ThreadPoolExecutor executor) {
            if (task instanceof InvokeTask invokeTask){
                Response response = Response.fail("当前服务器繁忙",invokeTask.request.getRequestId());
                invokeTask.ctx.writeAndFlush(response);
                return;
            }
            throw new RuntimeException("你的task有问题");
        }
    }

    class LimiterHandler extends ChannelDuplexHandler {
        private static final AttributeKey<Limiter> CHANNEL_LIMITER_KEY = AttributeKey.valueOf("channel_limiter_key");
        // 需要保证全局限流器，无论如何都要被释放掉
        private static final AttributeKey<AtomicInteger> GLOBAL_PERMITS = AttributeKey.valueOf("global_permits");

        @Override
        public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
            Limiter channelLimiter = ctx.channel().attr(CHANNEL_LIMITER_KEY).get();
            Request request = (Request) msg;
            if (!globalLimiter.tryAcquire()) {
                ctx.writeAndFlush(Response.fail("provider限流", request.getRequestId()));
                return;
            }
            if (!channelLimiter.tryAcquire()) {
                globalLimiter.release();
                ctx.writeAndFlush(Response.fail("provider限流", request.getRequestId()));
                return;
            }
            ctx.channel().attr(GLOBAL_PERMITS).get().incrementAndGet();
            ctx.fireChannelRead(request);
        }

        @Override
        public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
            promise.addListener(f -> {
                int remain = ctx.channel().attr(GLOBAL_PERMITS).get().getAndDecrement();
                if (remain > 0) {
                    ctx.channel().attr(CHANNEL_LIMITER_KEY).get().release();
                    globalLimiter.release();
                }
            });
            ctx.write(msg, promise);
        }

        @Override
        public void channelActive(ChannelHandlerContext ctx) throws Exception {
            Limiter channelLimiter = new RateLimiter(properties.getPreConsumerMaxRequest());
            ctx.channel().attr(CHANNEL_LIMITER_KEY).set(channelLimiter);
            ctx.channel().attr(GLOBAL_PERMITS).set(new AtomicInteger(0));
            ctx.fireChannelActive();
        }

        @Override
        public void channelInactive(ChannelHandlerContext ctx) throws Exception {
            int remain = ctx.channel().attr(GLOBAL_PERMITS).get().getAndSet(0);
            globalLimiter.release(remain);
            ctx.fireChannelInactive();
        }
    }

}

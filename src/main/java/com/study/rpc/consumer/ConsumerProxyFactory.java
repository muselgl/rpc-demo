package com.study.rpc.consumer;

import com.study.rpc.breaker.CircuitBreaker;
import com.study.rpc.breaker.CircuitBreakerManager;
import com.study.rpc.codec.SSDecoder;
import com.study.rpc.codec.SSEncoder;
import com.study.rpc.compress.CompressionManager;
import com.study.rpc.exception.RpcException;
import com.study.rpc.fallback.CacheFallBack;
import com.study.rpc.fallback.DefaultFallBack;
import com.study.rpc.fallback.MockFallBack;
import com.study.rpc.handler.HeartbeatHandler;
import com.study.rpc.handler.TrafficRecordHandler;
import com.study.rpc.loadbalance.LoadBalancer;
import com.study.rpc.loadbalance.RandomLoadBalancer;
import com.study.rpc.loadbalance.RoundRobinLoadBalancer;
import com.study.rpc.message.Request;
import com.study.rpc.message.Response;
import com.study.rpc.metrics.RpcCallMetrics;
import com.study.rpc.register.DefaultServiceRegistry;
import com.study.rpc.register.ServiceMetadata;
import com.study.rpc.register.ServiceRegistry;
import com.study.rpc.retry.RetryContext;
import com.study.rpc.retry.RetryPolicyManager;
import com.study.rpc.retry.RetryPolicy;
import com.study.rpc.retry.RetrySame;
import com.study.rpc.serialize.SerializerManager;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * @author liuguoliang
 */
@Slf4j
public class ConsumerProxyFactory {
    private final ConnectionManager connectionManager;

    private final ConsumerProperties consumerProperties;

    private final ServiceRegistry serviceRegistry;

    private final InFlightRequestManager inFlightRequestManager;

    private final CircuitBreakerManager circuitBreakerManager;

    private final DefaultFallBack fallBack;

    private final SerializerManager serializerManager = new SerializerManager();

    private final CompressionManager compressionManager = new CompressionManager();

    private final RetryPolicyManager retryPolicyManager;

    public ConsumerProxyFactory(ConsumerProperties properties) throws Exception {
        this.consumerProperties = properties;
        this.connectionManager = new ConnectionManager(createBootstrap(properties));
        this.serviceRegistry = new DefaultServiceRegistry();
        this.serviceRegistry.init(properties.getConfig());
        this.inFlightRequestManager = new InFlightRequestManager(properties);
        this.circuitBreakerManager = new CircuitBreakerManager(properties);
        this.fallBack = new DefaultFallBack(new CacheFallBack(), new MockFallBack());
        this.retryPolicyManager = new RetryPolicyManager();
    }

    @SuppressWarnings("unchecked")
    public <I> I createConsumerProxy(Class<I> interfaceClass) {
        return (I) Proxy.newProxyInstance(Thread.currentThread().getContextClassLoader(),
                new Class[]{interfaceClass},
                new ConsumerInvocationHandler<>(interfaceClass, createLoadBalancer(), createRetryPolicy()));
    }

    private RetryPolicy createRetryPolicy() {
        RetryPolicy retryPolicy = retryPolicyManager.getRetryPolicy(consumerProperties.getRetryPolicy());
        if (retryPolicy==null){
            throw new RpcException("不支持" + consumerProperties.getRetryPolicy() + "重试策略");
        }
        return retryPolicy;
    }

    private LoadBalancer createLoadBalancer() {
        return switch (consumerProperties.getLoadBalance()) {
            case "robin" -> new RoundRobinLoadBalancer();
            case "random" -> new RandomLoadBalancer();
            default -> throw new RuntimeException("不支持当前负载均衡策略");
        };
    }


    private class ConsumerInvocationHandler<I> implements InvocationHandler {

        final Class<I> interfaceClass;

        final LoadBalancer loadBalancer;

        final RetryPolicy retryPolicy;

        public ConsumerInvocationHandler(Class<I> interfaceClass, LoadBalancer loadBalancer, RetryPolicy retryPolicy) {
            this.interfaceClass = interfaceClass;
            this.loadBalancer = loadBalancer;
            this.retryPolicy = retryPolicy;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            //实现Object的方法
            if (method.getDeclaringClass() == Object.class) {
                return invokerObjectMethod(proxy, method, args);
            }
            /*
             * 通过负载均衡获取服务实例
             * 后续可以丰富负载均衡实现，通过添加上下文窗口，获取方法名来选择服务实例
             */
            //先不做细化 将常见metrics的时间视作开始时间 long startTime = System.currentTimeMillis();
            List<ServiceMetadata> serviceMetadata = new ArrayList<>(serviceRegistry.fetchServiceList(interfaceClass.getName()));
            ServiceMetadata provider = this.decideProvider(serviceMetadata);
            RpcCallMetrics metrics = RpcCallMetrics.createRpcCallMetrics(provider, method, args);
            if (provider == null) {
                return fallBack.fallBack(metrics);
            }
            // 构造请求对象
            Request request = buildRequest(method, args);

            CompletableFuture<Response> responseFuture = callRpcAsync(request, provider);
            Response response;
            CircuitBreaker circuitBreaker = circuitBreakerManager.createOrGetBreaker(provider);
            try {
                // 等待响应
                response = responseFuture.get(consumerProperties.getRequestTimeoutMs(), TimeUnit.MILLISECONDS);
                metrics.complete(response);
                circuitBreaker.recordRpc(metrics);
                fallBack.recordFallBack(metrics);
                return processResponse(response);
            } catch (Exception e) {
                metrics.errorComplete(e);
                circuitBreaker.recordRpc(metrics);
            }
            try {
                return processResponse(doRetry(metrics, serviceMetadata));
            } catch (Exception e) {
                return fallBack.fallBack(metrics);
            }

        }

        private ServiceMetadata decideProvider(List<ServiceMetadata> candidate) {
            while (!candidate.isEmpty()) {
                ServiceMetadata select = this.loadBalancer.select(candidate);
                CircuitBreaker circuitBreaker = circuitBreakerManager.createOrGetBreaker(select);
                if (circuitBreaker.allowRequest()) {
                    return select;
                }
                candidate.remove(select);
            }
            return null;
        }

        private Response doRetry(RpcCallMetrics metrics, List<ServiceMetadata> serviceMetadata) throws Exception {
            Throwable e = metrics.getThrowable();
            if (e instanceof ExecutionException ee && ee.getCause() instanceof RpcException rpcException && !rpcException.retry()) {
                throw rpcException;
            }
            Response response;
            //重试
            long retryTimeoutMs = consumerProperties.getMethodTimeoutMs() - metrics.getDuration();
            if (retryTimeoutMs <= 0) {
                throw new TimeoutException();
            }
            RetryContext retryContext = createRetryContextFromFailMetrics(metrics, serviceMetadata, retryTimeoutMs);
            response = this.retryPolicy.retry(retryContext);
            return response;
        }

        private RetryContext createRetryContextFromFailMetrics(RpcCallMetrics metrics, List<ServiceMetadata> serviceMetadata, long retryTimeoutMs) {
            RetryContext retryContext = new RetryContext();
            retryContext.setFailService(metrics.getProvider());
            retryContext.setServiceMetadataList(serviceMetadata);
            retryContext.setMethodTimeoutMs(retryTimeoutMs);
            retryContext.setRequestTimeoutMs(consumerProperties.getRequestTimeoutMs());
            retryContext.setDoRpcFunction((provider) -> {
                CircuitBreaker breaker = circuitBreakerManager.createOrGetBreaker(provider);
                if (!breaker.allowRequest()) {
                    CompletableFuture<Response> failFuture = new CompletableFuture<>();
                    failFuture.completeExceptionally(new RpcException("当前provider不支持请求"));
                    return failFuture;
                }
                RpcCallMetrics retryMetrics = RpcCallMetrics.createRpcCallMetrics(provider, metrics.getMethod(), metrics.getParams());

                CompletableFuture<Response> completableFuture = callRpcAsync(buildRequest(metrics.getMethod(), metrics.getParams()), provider);
                completableFuture.whenComplete((r, retryE) -> {
                    if (retryE != null) {
                        retryMetrics.errorComplete(retryE);
                    } else {
                        retryMetrics.complete(r);
                    }
                    breaker.recordRpc(retryMetrics);
                });
                return completableFuture;
            });
            retryContext.setLoadBalancer(loadBalancer);
            return retryContext;
        }

        /**
         * 异步调用请求，方便重试策略的实现，当不成功的时候不直接抛出异常，在responseFuture里面异常结束
         * 获取结果的时候有异常进行重试
         */
        private CompletableFuture<Response> callRpcAsync(Request request, ServiceMetadata serviceMetadata) {
            CompletableFuture<Response> responseFuture = inFlightRequestManager.inFlightRequest(request, consumerProperties.getRequestTimeoutMs(), serviceMetadata);

            Channel channel = connectionManager.getChannel(serviceMetadata.getHost(), serviceMetadata.getPort());
            if (channel == null) {
                responseFuture.completeExceptionally(new RpcException("provider 连接失败"));
                return responseFuture;
            }

            // 需要调用在途请求管理器
            channel.writeAndFlush(request).addListener((f) -> {
                log.info("发送了request{}", request.getRequestId());
                if (!f.isSuccess()) {
                    responseFuture.completeExceptionally(f.cause());
                }
            });
            return responseFuture;
        }

        private static Object processResponse(Response response) {
            if (response.getCode() == 200) {
                return response.getResult();
            } else {
                throw new RpcException(response.getErrorMessage());
            }
        }

        private Request buildRequest(Method method, Object[] args) {
            Request request = new Request();
            request.setServiceName(interfaceClass.getName());
            request.setMethodName(method.getName());
            request.setParamsName(method.getParameterTypes());
            request.setParams(args);
            return request;
        }

        private Object invokerObjectMethod(Object proxy, Method method, Object[] args) {
            if (method.getName().equals("toString")) {
                return "Proxy Consumer " + interfaceClass.getName();
            }
            if (method.getName().equals("equals")) {
                return proxy == args[0];
            }
            if (method.getName().equals("hashCode")) {
                return System.identityHashCode(proxy);
            }
            throw new UnsupportedOperationException("当前代理对象不支持" + method.getName() + "操作");
        }
    }


    private Bootstrap createBootstrap(ConsumerProperties properties) {
        Bootstrap bootstrap = new Bootstrap();
        bootstrap.group(new NioEventLoopGroup(properties.getWorkThreadNum()))
                .channel(NioSocketChannel.class)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, properties.getConnectTimeoutMs())
                .option(ChannelOption.SO_KEEPALIVE, true)
                .option(ChannelOption.TCP_NODELAY, true)
                .handler(new ChannelInitializer<NioSocketChannel>() {
                    @Override
                    protected void initChannel(NioSocketChannel ch) throws Exception {
                        ch.pipeline()
                                .addLast(new TrafficRecordHandler())
                                .addLast(new SSDecoder())
                                .addLast(new SSEncoder())
                                .addLast(new HeartbeatHandler())
                                .addLast(new ConsumerHandler());
                    }
                });
        return bootstrap;
    }


    private class ConsumerHandler extends SimpleChannelInboundHandler<Response> {
        @Override
        protected void channelRead0(ChannelHandlerContext channelHandlerContext, Response response) throws Exception {
            inFlightRequestManager.completeRequest(response.getRequestId(), response);
        }

        @Override
        public void channelActive(ChannelHandlerContext ctx) throws Exception {
            log.info("地址{}连接了", ctx.channel().remoteAddress());
            ctx.channel().attr(SSEncoder.SERIALIZE_KEY).set(consumerProperties.getSerializer());
            ctx.channel().attr(SSEncoder.SERIALIZER_MANAGER_KEY).set(serializerManager);

            ctx.channel().attr(SSEncoder.COMPRESSION_KEY).set(consumerProperties.getCompress());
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
}

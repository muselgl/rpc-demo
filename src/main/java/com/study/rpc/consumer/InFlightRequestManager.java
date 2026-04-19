package com.study.rpc.consumer;

import com.study.rpc.exception.LimiterException;
import com.study.rpc.limit.ConcurrencyLimiter;
import com.study.rpc.limit.Limiter;
import com.study.rpc.limit.RateLimiter;
import com.study.rpc.message.Request;
import com.study.rpc.message.Response;
import com.study.rpc.register.ServiceMetadata;
import io.netty.util.HashedWheelTimer;
import io.netty.util.Timeout;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * 在途请求管理器
 * 客户端限流
 *
 * @author liuguoliang
 */
@Slf4j
public class InFlightRequestManager {
    //在途请求
    private final Map<Integer, CompletableFuture<Response>> inFlightRequestTable;

    private final HashedWheelTimer hashedWheelTimer;

    private final Limiter globalLimiter;

    private final Map<ServiceMetadata,Limiter> channelLimiterTable;
    private final ConsumerProperties properties;

    public InFlightRequestManager(ConsumerProperties properties) {
        this.globalLimiter = new ConcurrencyLimiter(properties.getRpcPerSecond());
        this.hashedWheelTimer = new HashedWheelTimer(100, TimeUnit.MILLISECONDS, 256);
        this.inFlightRequestTable = new ConcurrentHashMap<>();
        this.channelLimiterTable = new ConcurrentHashMap<>();
        this.properties = properties;
    }

    public CompletableFuture<Response> inFlightRequest(Request request, long timeoutMs,ServiceMetadata metadata) {
        CompletableFuture<Response> responseFuture = new CompletableFuture<>();
        inFlightRequestTable.put(request.getRequestId(), responseFuture);
        if (!globalLimiter.tryAcquire()){
            responseFuture.completeExceptionally(new LimiterException("全局限流,当前在途请求超过阈值"));
            return responseFuture;
        }
        Limiter channelLimiter = channelLimiterTable.computeIfAbsent(metadata, k -> new RateLimiter(properties.getRpcPerChannel()));
        if (!channelLimiter.tryAcquire()){
            globalLimiter.release();
            responseFuture.completeExceptionally(new LimiterException("channel限流,当前在途请求超过阈值"));
            return responseFuture;
        }
        // 使用netty的时间轮做方法超时异常结束的定时任务
        Timeout timeout = hashedWheelTimer.newTimeout((t) -> responseFuture.completeExceptionally(new TimeoutException()),
                timeoutMs, TimeUnit.MILLISECONDS);
        responseFuture.whenComplete((r, e) -> {
            globalLimiter.release();
            channelLimiter.release();
            inFlightRequestTable.remove(request.getRequestId());
            timeout.cancel();
        });
        return responseFuture;
    }

    public boolean completeRequest(int requestId,Response response){
        CompletableFuture<Response> future = inFlightRequestTable.remove(requestId);
        if (future==null){
            log.warn("requestId:{} 空闲返回",requestId);
            return false;
        }
        return future.complete(response);
    }

    public boolean completeExceptionallyRequest(int requestId,Exception e){
        CompletableFuture<Response> future = inFlightRequestTable.remove(requestId);
        if (future==null){
            log.warn("requestId:{} 空闲返回",requestId);
            return false;
        }
        return future.completeExceptionally(e);
    }

}

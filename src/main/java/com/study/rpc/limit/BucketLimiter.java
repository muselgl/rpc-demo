package com.study.rpc.limit;

import io.netty.channel.DefaultEventLoop;
import io.netty.channel.EventLoop;
import io.netty.util.concurrent.ScheduledFuture;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 *  令牌桶限流器
 */
@Deprecated
public class BucketLimiter implements Limiter{
    private static final EventLoop REFILL_EVENT_LOOP = new DefaultEventLoop(r -> {
        // 允许 JVM 在非守护线程全部结束后自动退出，而不必显式关闭这个 EventLoop
        Thread thread = new Thread(r);
        thread.setDaemon(true);
        return thread;
    });

    private final AtomicInteger tokens;

    private final ScheduledFuture<?> refillSchedule;
    public BucketLimiter(int permitsPerSecond) {
        this.tokens = new AtomicInteger(permitsPerSecond);
        refillSchedule = REFILL_EVENT_LOOP.scheduleAtFixedRate(() -> tokens.set(permitsPerSecond), 1, 1, TimeUnit.SECONDS);
    }

    public void destroy(){
        refillSchedule.cancel(false);
    }
    @Override
    public boolean tryAcquire() {
        while (true){
            int currentToken = tokens.get();
            if (currentToken<=0){
                return false;
            }
            if (tokens.compareAndSet(currentToken,currentToken-1)) {
                return true;
            }
        }
    }

    @Override
    public void release(int permits) {
    }
}

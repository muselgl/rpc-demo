package com.study.rpc.limit;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 速率限流器，通过记录下一次获取令牌的时间，来判断是否可以获取令牌
 */
public class RateLimiter implements Limiter {

    private static final int MAX_TRY_ACQUIRE = 512;
    private static final long MAX_QUEUE_NS = TimeUnit.MILLISECONDS.toNanos(500);

    private final AtomicLong nextTokenNs;

    private final long intervalNs;

    public RateLimiter(int limitPerSecond) {
        this.intervalNs = TimeUnit.SECONDS.toNanos(1L) / limitPerSecond;
        this.nextTokenNs = new AtomicLong(0);
    }

    @Override
    public boolean tryAcquire() {
        long now = System.nanoTime();
        for (int i = 0; i < MAX_TRY_ACQUIRE; i++) {
            long pre = nextTokenNs.get();
            if (now + MAX_QUEUE_NS < pre) {
                return false;
            }
            if (nextTokenNs.compareAndSet(pre, Math.max(now, pre) + intervalNs)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void release(int count) {

    }
}

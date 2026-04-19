package com.study.rpc.breaker;

import com.study.rpc.metrics.RpcCallMetrics;
import lombok.Data;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 响应时间熔断器
 */
@Data
public class ResponseTimeCircuitBreaker implements CircuitBreaker {

    private final AtomicReference<State> stateReference = new AtomicReference<>(State.CLOSE);

    private final double slowRatio = 0.3;

    private final int minRequest = 5;

    private long breakMs = 10000;

    private long windowsDurationMs = 10000;

    private long slotMs = 1000;

    private long slowRequestMs = 2000;

    private final Slot[] slots = new Slot[(int) (windowsDurationMs / slotMs)];

    private volatile int currentIndex = 0;

    private volatile long currentTime = System.currentTimeMillis() / slotMs * slotMs;

    private volatile long breakStartTime = 0;

    private final Lock sliderLock = new ReentrantLock();


    public ResponseTimeCircuitBreaker() {
        for (int i = 0; i < slots.length; i++) {
            slots[i] = new Slot();
        }
    }

    @Override
    public boolean allowRequest() {
        State current = stateReference.get();  // 只读一次
        return switch (current) {
            case CLOSE -> true;
            case HALF_OPEN -> false;
            case OPEN -> {
                if (System.currentTimeMillis() - breakStartTime < breakMs) {
                    yield false;
                }
                yield stateReference.compareAndSet(State.OPEN, State.HALF_OPEN);
            }
        };
    }

    @Override
    public void recordRpc(RpcCallMetrics metrics) {
        // 计算当前指针的位置
        long now = System.currentTimeMillis();
        slideWindowIfNecessary(now);
        boolean slowRequest = !metrics.isComplete() || metrics.getDuration() > slowRequestMs;
        switch (stateReference.get()) {
            case OPEN -> processOpen(slowRequest);
            case CLOSE -> processClose(slowRequest);
            case HALF_OPEN -> processHalfOpen(slowRequest);
        }
    }

    private void processOpen(boolean slowRequest) {
    }

    private void processClose(boolean slowRequest) {
        if (!slowRequest) {
            slots[currentIndex].requestCount.incrementAndGet();
            return;
        }
        slots[currentIndex].requestCount.incrementAndGet();
        slots[currentIndex].errorRequestCount.incrementAndGet();

        int requestTotal = 0;
        int errorRequestTotal = 0;
        for (Slot slot : slots) {
            requestTotal += slot.requestCount.get();
            errorRequestTotal += slot.errorRequestCount.get();
        }
        if (requestTotal<minRequest){
            return;
        }
        double errorRatio = errorRequestTotal *1.0 / requestTotal ;
        if (errorRatio>slowRatio&&stateReference.compareAndSet(State.CLOSE,State.OPEN)){
            this.breakStartTime = System.currentTimeMillis();
        }
    }

    private void processHalfOpen(boolean slowRequest) {
        if (!slowRequest){
            stateReference.compareAndSet(State.HALF_OPEN,State.CLOSE);
            slots[currentIndex].requestCount.incrementAndGet();
            return;
        }
        if (stateReference.compareAndSet(State.HALF_OPEN,State.OPEN)){
            slots[currentIndex].requestCount.incrementAndGet();
            slots[currentIndex].errorRequestCount.incrementAndGet();
            this.breakStartTime = System.currentTimeMillis();
        }
    }

    private void slideWindowIfNecessary(long now) {
        if (now - currentTime < slotMs) {
            return;
        }
        try {
            sliderLock.lock();
            int diff = (int) ((now - currentTime) / slotMs);
            if (diff <= 0) {
                return;
            }
            int step = Math.min(diff, slots.length);
            for (int i = 0; i < step; i++) {
                int updateIndex = (currentIndex + i + 1) % slots.length;
                slots[updateIndex].requestCount.set(0);
                slots[updateIndex].errorRequestCount.set(0);
            }
            currentIndex = (currentIndex + diff) % slots.length;
            currentTime = now / slotMs * slotMs;

        } finally {
            sliderLock.unlock();
        }
    }

    /**
     * 使用滑动数组，根据请求次数和异常次数的比例来判断是否进行熔断
     */
    private static class Slot {
        AtomicInteger requestCount = new AtomicInteger(0);
        AtomicInteger errorRequestCount = new AtomicInteger(0);
    }
}

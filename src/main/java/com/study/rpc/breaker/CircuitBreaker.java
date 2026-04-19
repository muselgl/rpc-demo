package com.study.rpc.breaker;

import com.study.rpc.metrics.RpcCallMetrics;

/**
 * 熔断器
 * @author liuguoliang
 */
public interface CircuitBreaker {

    boolean allowRequest();

    void recordRpc(RpcCallMetrics metrics);

    enum State{
        OPEN,CLOSE,HALF_OPEN
    }
}

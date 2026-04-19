package com.study.rpc.fallback;

import com.study.rpc.metrics.RpcCallMetrics;

/**
 * @author liuguoliang
 */
public interface FallBack {
    Object fallBack(RpcCallMetrics metrics) throws Exception;

    default void recordFallBack(RpcCallMetrics metrics){

    }
}

package com.study.rpc.fallback;

import com.study.rpc.metrics.RpcCallMetrics;
import lombok.extern.slf4j.Slf4j;

/**
 * @author liuguoliang
 */
@Slf4j
public class DefaultFallBack implements FallBack {

    private final CacheFallBack cacheFallBack;
    private final MockFallBack mockFallBack;

    public DefaultFallBack(CacheFallBack cacheFallBack, MockFallBack mockFallBack) {
        this.cacheFallBack = cacheFallBack;
        this.mockFallBack = mockFallBack;
    }


    @Override
    public Object fallBack(RpcCallMetrics metrics) throws Exception {
        try {
            return cacheFallBack.fallBack(metrics);
        } catch (Exception e) {
            log.warn("缓存降级没有生效");
            return mockFallBack.fallBack(metrics);
        }
    }

    @Override
    public void recordFallBack(RpcCallMetrics metrics) {
        cacheFallBack.recordFallBack(metrics);
        mockFallBack.recordFallBack(metrics);
    }
}

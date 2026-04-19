package com.study.rpc.fallback;

import com.study.rpc.exception.RpcException;
import com.study.rpc.metrics.RpcCallMetrics;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author liuguoliang
 */
@Slf4j
public class CacheFallBack implements FallBack{

    private static final Map<InvokeKey,Object> rpcResultCache = new ConcurrentHashMap<>();

    private final Object NULL_OBJECT = new Object();

    @Override
    public Object fallBack(RpcCallMetrics metrics) throws Exception {
        InvokeKey key = new InvokeKey(metrics.getMethod(),metrics.getParams());
        Object result = rpcResultCache.get(key);
        if (result==NULL_OBJECT){
            return null;
        }
        if (result == null){
            log.warn("当前服务没有对应的缓存");
            throw new RpcException("当前服务没有对应的缓存");
        }
        return result;
    }

    @Override
    public void recordFallBack(RpcCallMetrics metrics) {
        InvokeKey key = new InvokeKey(metrics.getMethod(),metrics.getParams());
        Object result = metrics.getResult();
        if (result==null){
            result = NULL_OBJECT;
        }
        rpcResultCache.put(key,result);
    }

    @Data
    private static class InvokeKey {
        Method method;
        Object[] params;

        public InvokeKey() {
        }

        public InvokeKey(Method method, Object[] params) {
            this.method = method;
            this.params = params;
        }

        @Override
        public int hashCode() {
            return Objects.hash(method,Arrays.hashCode(params));
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof InvokeKey other)) return false;
            return method.equals(other.method) && Arrays.deepEquals(params,other.params);
        }
    }
}

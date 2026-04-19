package com.study.rpc.fallback;

import com.study.rpc.exception.RpcException;
import com.study.rpc.metrics.RpcCallMetrics;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author liuguoliang
 */
public class MockFallBack implements FallBack{

    //添加降级对象缓存
    private static final Map<Class<?>,Object> mockObjectCache = new ConcurrentHashMap<>();
    @Override
    public Object fallBack(RpcCallMetrics metrics) throws Exception{
        Method method = metrics.getMethod();
        RpcFallBack annotation = method.getDeclaringClass().getAnnotation(RpcFallBack.class);
        if (annotation==null){
            throw new RpcException("没有对应的降级实现");
        }
        Class<?> implClass = annotation.value();
        if (!method.getDeclaringClass().isAssignableFrom(implClass)){
            throw new RpcException("标注的降级类不是当前接口类的实现类");
        }
        Object mockObject = mockObjectCache.computeIfAbsent(implClass,this::createMockObject);
        return method.invoke(mockObject,metrics.getParams());
    }

    private Object createMockObject(Class<?> implClass)  {
        try {
            return implClass.getConstructor().newInstance();
        } catch (Exception e) {
            throw new RpcException("创建mock对象失败",e);
        }
    }
}

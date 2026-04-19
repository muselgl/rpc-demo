package com.study.rpc.provider;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author liuguoliang
 */
public class ProviderRegistry {
    /**
     * 通过注册接口的全类名和对应的实现类
     */
    private final Map<String, Invocation<?>> serviceInstanceMap = new ConcurrentHashMap<>();
    public <I> void registry(Class<I> interfaceClass,I serviceInstance){
        if (!interfaceClass.isInterface()) {
            throw new RuntimeException("注册的类型必须是一个接口");
        }
        if (serviceInstanceMap.putIfAbsent(interfaceClass.getName(),new Invocation<>(interfaceClass,serviceInstance))!=null){
            throw new RuntimeException(interfaceClass.getName()+"重复注册");
        }
    }

    public Invocation<?> findService(String className){
        return serviceInstanceMap.get(className);
    }

    public List<String> allServiceName(){
        return new ArrayList<>(serviceInstanceMap.keySet());
    }

    static class Invocation<I>{
        I serviceInstance;
        final Class<I> interfaceName;
        public Invocation(Class<I> interfaceName, I serviceInstance) {
            this.interfaceName = interfaceName;
            this.serviceInstance = serviceInstance;
        }

        public Object invoke(String methodName,Class<?>[] paramsName, Object[] params) throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
            Method method = interfaceName.getDeclaredMethod(methodName,paramsName);
            return method.invoke(serviceInstance,params);
        }
    }

}

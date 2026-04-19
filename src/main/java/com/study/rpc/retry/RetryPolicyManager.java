package com.study.rpc.retry;

import com.study.rpc.spi.Spi;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.ServiceLoader;

/**
 * @author liuguoliang
 */
@Slf4j
public class RetryPolicyManager {
    private static final Map<String,RetryPolicy> retryPolicyMap = new HashMap<>();

    public RetryPolicyManager(){
        init();
    }
    public RetryPolicy getRetryPolicy(String name) {
        return retryPolicyMap.get(name.toUpperCase(Locale.ROOT));
    }
    private void init() {
        ServiceLoader<RetryPolicy> serializerServiceLoader = ServiceLoader.load(RetryPolicy.class);
        for (RetryPolicy retryPolicy : serializerServiceLoader){
            Class<? extends RetryPolicy> policyClass = retryPolicy.getClass();
            if (!policyClass.isAnnotationPresent(Spi.class)) {
                log.warn("当前的重试策略{}没有Spi注解",policyClass);
            }
            Spi spi = policyClass.getAnnotation(Spi.class);
            if (retryPolicyMap.put(spi.name().toUpperCase(Locale.ROOT),retryPolicy)!=null) {
                throw new RuntimeException("序列化器的"+spi.name()+"名字重复");
            }
        }
    }
}

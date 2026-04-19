package com.study.rpc.breaker;

import com.study.rpc.consumer.ConsumerProperties;
import com.study.rpc.metrics.RpcCallMetrics;
import com.study.rpc.register.ServiceMetadata;
import lombok.Data;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author liuguoliang
 */
@Data
public class CircuitBreakerManager {

    private static Map<ServiceMetadata, CircuitBreaker> circuitBreakerMap = new ConcurrentHashMap<>();

    public CircuitBreaker createOrGetBreaker(ServiceMetadata metadata){
        return circuitBreakerMap.computeIfAbsent(metadata,this::createBreaker);
    }

    private CircuitBreaker createBreaker(ServiceMetadata metadata){
        return new ResponseTimeCircuitBreaker();
    }

    public CircuitBreakerManager(){

    }

    public CircuitBreakerManager(ConsumerProperties properties){

    }


}

package com.study.rpc.loadbalance;

import com.study.rpc.register.ServiceMetadata;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author liuguoliang
 */
public class RoundRobinLoadBalancer implements LoadBalancer{
    private final AtomicInteger index = new AtomicInteger();
    @Override
    public ServiceMetadata select(List<ServiceMetadata> metadataList) {
        int metadataIndex = index.getAndIncrement()%metadataList.size();
        return metadataList.get(Math.abs(metadataIndex));
    }
}

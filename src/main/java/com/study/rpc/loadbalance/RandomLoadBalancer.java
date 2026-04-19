package com.study.rpc.loadbalance;

import com.study.rpc.register.ServiceMetadata;

import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author liuguoliang
 */
public class RandomLoadBalancer implements LoadBalancer{
    private final Random index = new Random();
    @Override
    public ServiceMetadata select(List<ServiceMetadata> metadataList) {
        int metadataIndex = index.nextInt(0,metadataList.size());
        return metadataList.get(Math.abs(metadataIndex));
    }
}

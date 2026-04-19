package com.study.rpc.loadbalance;

import com.study.rpc.register.ServiceMetadata;

import java.util.List;

/**
 * @author liuguoliang
 */
public interface LoadBalancer {
    ServiceMetadata select(List<ServiceMetadata> metadataList);
}

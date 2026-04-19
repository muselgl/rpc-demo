package com.study.rpc.retry;

import com.study.rpc.loadbalance.LoadBalancer;
import com.study.rpc.message.Response;
import com.study.rpc.register.ServiceMetadata;
import lombok.Data;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * @author liuguoliang
 */
@Data
public class RetryContext {
    private ServiceMetadata failService;
    private List<ServiceMetadata> serviceMetadataList;
    private long methodTimeoutMs;
    private long requestTimeoutMs;
    private LoadBalancer loadBalancer;
    private Function<ServiceMetadata,CompletableFuture<Response>> doRpcFunction;
    public CompletableFuture<Response> doRpc(ServiceMetadata serviceMetadata){
        return doRpcFunction.apply(serviceMetadata);
    };
}

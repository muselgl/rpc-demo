package com.study.rpc.retry;

import com.study.rpc.exception.RpcException;
import com.study.rpc.message.Response;
import com.study.rpc.register.ServiceMetadata;
import com.study.rpc.spi.Spi;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * @author liuguoliang
 */
@Slf4j
@Spi(name = "failover", code = 1)
public class FailoverRetryPolicy implements RetryPolicy {
    @Override
    public Response retry(RetryContext context) throws Exception {
        List<ServiceMetadata> serviceMetadataList = new ArrayList<>(context.getServiceMetadataList());
        serviceMetadataList.remove(context.getFailService());
        if (serviceMetadataList.isEmpty()) {
            throw new RpcException("没有可用的provider");
        }
        ServiceMetadata failoverMetadata = context.getLoadBalancer().select(serviceMetadataList);
        CompletableFuture<Response> responseFuture = context.doRpc(failoverMetadata);
        return (Response) responseFuture.get(Math.min(context.getMethodTimeoutMs(), context.getRequestTimeoutMs()), TimeUnit.MILLISECONDS);
    }

}

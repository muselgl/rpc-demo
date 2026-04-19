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
@Spi(name = "forking", code = 0)
public class ForkingRetryPolicy implements RetryPolicy{
    @Override
    public Response retry(RetryContext context) throws Exception{
        List<ServiceMetadata> serviceMetadata = new ArrayList<>(context.getServiceMetadataList());
        serviceMetadata.remove(context.getFailService());
        if (serviceMetadata.isEmpty()){
            throw new RpcException("没有可用的provider");
        }
        CompletableFuture[] responseFutures = new CompletableFuture[serviceMetadata.size()];
        for (int i=0;i<serviceMetadata.size();i++){
            responseFutures[i] = context.doRpc(serviceMetadata.get(i));
        }
        CompletableFuture<Object> responseFuture = CompletableFuture.anyOf(responseFutures);
        return (Response) responseFuture.get(Math.min(context.getMethodTimeoutMs(),context.getRequestTimeoutMs()),TimeUnit.MILLISECONDS);
    }

}

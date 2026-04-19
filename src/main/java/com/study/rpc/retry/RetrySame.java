package com.study.rpc.retry;

import com.study.rpc.message.Response;
import com.study.rpc.spi.Spi;
import lombok.extern.slf4j.Slf4j;

import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * @author liuguoliang
 */
@Slf4j
@Spi(name = "same",code = 2)
public class RetrySame implements RetryPolicy{

    final int retryMax = 3;
    final Random random = new Random();
    @Override
    public Response retry(RetryContext retryContext) throws Exception{
        long startTime = System.currentTimeMillis();
        int retryCount = 0;
        // 每次重试时需要有间隔，指数回避
        while (retryCount<retryMax){
            long nextDelay = nextDelay(retryCount);
            if (nextDelay>1000){
                nextDelay = 1000;
            }
            long methodTimeoutMs = retryContext.getMethodTimeoutMs() - (System.currentTimeMillis()-startTime);
            if (methodTimeoutMs<=0 || nextDelay>=methodTimeoutMs){
                throw new TimeoutException();
            }
            Thread.sleep(nextDelay);
            try {
                CompletableFuture<Response> responseFuture = retryContext.doRpc(retryContext.getFailService());
                return responseFuture.get(Math.min(methodTimeoutMs,retryContext.getRequestTimeoutMs()),TimeUnit.MILLISECONDS);
            }catch (Exception e){
                log.error("重试发生错误，这是第{}次重试",retryCount);
            }
            retryCount++;
        }
        throw new TimeoutException();
    }

    private long nextDelay(int retryCount){
        return 100*(1L <<retryCount) +random.nextInt(0,50);
    }
}

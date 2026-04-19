package com.study.rpc.metrics;

import com.study.rpc.message.Response;
import com.study.rpc.register.ServiceMetadata;
import lombok.Data;

import java.lang.reflect.Method;

/**
 * 判断是否进行降级的指标
 */
@Data
public class RpcCallMetrics {
    private boolean complete;
    private Throwable throwable;
    private long duration;
    private ServiceMetadata provider;
    private long startTime;
    private Method method;
    private Object[] params;
    private Object result;
    private RpcCallMetrics(){

    }

    public static RpcCallMetrics createRpcCallMetrics(ServiceMetadata provider,Method method,Object[] params){
        RpcCallMetrics metrics = new RpcCallMetrics();
        metrics.startTime = System.currentTimeMillis();
        metrics.provider = provider;
        metrics.method = method;
        metrics.params = params;
        return metrics;
    }

    public void complete(Response response){
        this.complete = true;
        this.duration = System.currentTimeMillis() - startTime;
        this.result = response.getResult();
    }

    public void errorComplete(Throwable e){
        this.complete = false;
        this.throwable = e;
        this.duration = System.currentTimeMillis() - startTime;
    }
}

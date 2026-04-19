package com.study.rpc.message;

import lombok.Data;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author liuguoliang
 */
@Data
public class Request {
    private static AtomicInteger REQUEST_ID = new AtomicInteger(0);
    // 请求ID，用于多路复用时匹配请求和响应
    private int requestId = REQUEST_ID.getAndIncrement();
    private String serviceName;
    private String methodName;
    private Class<?>[] paramsName;
    private Object[] params;
}

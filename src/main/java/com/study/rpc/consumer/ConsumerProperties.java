package com.study.rpc.consumer;

import com.study.rpc.register.RegistryConfig;
import lombok.Data;

/**
 * @author liuguoliang
 */
@Data
public class ConsumerProperties {
    private Integer workThreadNum = 4;
    private Integer connectTimeoutMs = 3000;
    private Integer requestTimeoutMs = 3000;
    private Integer methodTimeoutMs = 10000;
    private String loadBalance = "robin";
    private String retryPolicy = "same";
    private String limiter = "concurrent";
    private int rpcPerSecond = 10;
    private int rpcPerChannel = 5;
    private double slowRequestRatio = 0.5;
    private int slowRequestMs = 1000;
    private String serializer = "json";
    private String compress = "none";
    private RegistryConfig config = new RegistryConfig();
}

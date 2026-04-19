package com.study.rpc.provider;

import com.study.rpc.register.RegistryConfig;
import lombok.Data;

/**
 * @author liuguoliang
 */
@Data
public class ProviderProperties {
    private String host = "127.0.0.1";
    private int port;
    private Integer workThreadNum = 4;
    private int preConsumerMaxRequest = 5;
    private int rpcCallLimiter = 10;
    private String serializer = "json";
    private String compress = "none";
    private RegistryConfig config = new RegistryConfig();
}

package com.study.rpc.register;

import lombok.Data;

/**
 * @author liuguoliang
 */
@Data
public class ServiceMetadata {
    private String host;
    private int port;
    private String serviceName;
}

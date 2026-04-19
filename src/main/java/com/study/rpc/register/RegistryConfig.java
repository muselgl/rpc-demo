package com.study.rpc.register;

import lombok.Data;

/**
 * @author liuguoliang
 */
@Data
public class RegistryConfig {
    private String registryType = "zookeeper";
    private String connectString;
}

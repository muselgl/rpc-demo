package com.study.rpc.provider;

import com.study.rpc.api.Add;
import com.study.rpc.register.RegistryConfig;

/**
 * @author liuguoliang
 */
public class ProviderApp {
    public static void main(String[] args) throws Exception {
        RegistryConfig config = new RegistryConfig();
        config.setConnectString("127.0.0.1:2181");
        config.setRegistryType("zookeeper");
        ProviderProperties properties = new ProviderProperties();
        properties.setConfig(config);
        properties.setHost("127.0.0.1");
        properties.setPort(8887);
        ProviderServer server = new ProviderServer(properties);
        server.registry(Add.class,new AddImpl());
        server.start();
    }
}

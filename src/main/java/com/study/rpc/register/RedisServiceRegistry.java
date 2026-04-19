package com.study.rpc.register;

import java.util.List;

/**
 * @author liuguoliang
 */
public class RedisServiceRegistry implements ServiceRegistry{
    @Override
    public void init(RegistryConfig config) throws Exception {
    }

    @Override
    public void registryService(ServiceMetadata metaData) {
        throw new RuntimeException("暂时不支持这些操作");
    }

    @Override
    public List<ServiceMetadata> fetchServiceList(String serviceName)throws Exception {
        return null;
    }
}

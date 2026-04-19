package com.study.rpc.register;

import java.util.List;

/**
 * 服务注册
 * 注册服务 查询服务
 * @author liuguoliang
 */
public interface ServiceRegistry {

    void init(RegistryConfig config) throws Exception;

    void  registryService(ServiceMetadata metaData);

    List<ServiceMetadata> fetchServiceList(String serviceName) throws Exception;
}

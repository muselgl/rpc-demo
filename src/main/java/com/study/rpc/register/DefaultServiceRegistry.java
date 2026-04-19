package com.study.rpc.register;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 默认的服务注册中心，装饰器模式
 *
 * @author liuguoliang
 */
@Slf4j
public class DefaultServiceRegistry implements ServiceRegistry {
    private ServiceRegistry delegate;

    private final Map<String, List<ServiceMetadata>> cache = new ConcurrentHashMap<>();

    @Override
    public void init(RegistryConfig config) throws Exception {
        this.delegate = createServiceRegistry(config);
        delegate.init(config);
    }

    @Override
    public void registryService(ServiceMetadata metaData) {
        log.info("向{}注册中心注册了一个服务{}", delegate.getClass().getName(), metaData.getServiceName());
        delegate.registryService(metaData);
    }

    @Override
    public List<ServiceMetadata> fetchServiceList(String serviceName) {
        try {
            List<ServiceMetadata> serviceMetadata = delegate.fetchServiceList(serviceName);
            cache.put(serviceName, serviceMetadata);
            return serviceMetadata;
        } catch (Exception e) {
            log.error("{}注册中心查询{}异常",delegate.getClass().getSimpleName(),serviceName,e);
            return cache.getOrDefault(serviceName,new ArrayList<>());
        }
    }

    private ServiceRegistry createServiceRegistry(RegistryConfig config) {
        if (config.getRegistryType().equals("zookeeper")) {
            return new ZookeeperServiceRegistry();
        }
        if (config.getRegistryType().equals("redis")) {
            return new RedisServiceRegistry();
        }
        throw new RuntimeException("不支持当前服务" + config.getRegistryType());
    }
}

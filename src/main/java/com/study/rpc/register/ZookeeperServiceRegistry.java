package com.study.rpc.register;

import lombok.extern.slf4j.Slf4j;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.apache.curator.x.discovery.ServiceDiscovery;
import org.apache.curator.x.discovery.ServiceDiscoveryBuilder;
import org.apache.curator.x.discovery.ServiceInstance;
import org.apache.curator.x.discovery.details.JsonInstanceSerializer;

import java.util.List;

/**
 * @author liuguoliang
 */
@Slf4j
public class ZookeeperServiceRegistry implements ServiceRegistry {

    private final static String BASE_PATH = "/shengsheng/rpc";
    private CuratorFramework client;
    private ServiceDiscovery<ServiceMetadata> discovery;

    @Override
    public void init(RegistryConfig config) throws Exception {
        client = CuratorFrameworkFactory.builder()
                .connectString(config.getConnectString())
                .connectionTimeoutMs(3000)
                .sessionTimeoutMs(50000)
                .retryPolicy(new ExponentialBackoffRetry(1000, 3)).build();
        client.start();

        discovery = ServiceDiscoveryBuilder.builder(ServiceMetadata.class)
                .client(client)
                .basePath(BASE_PATH)
                .serializer(new JsonInstanceSerializer<>(ServiceMetadata.class))
                .build();
        discovery.start();
    }

    @Override
    public void registryService(ServiceMetadata metaData) {
        try {
            ServiceInstance<ServiceMetadata> instance = ServiceInstance.<ServiceMetadata>builder()
                    .name(metaData.getServiceName())
                    .address(metaData.getHost())
                    .port(metaData.getPort())
                    .payload(metaData).build();
            discovery.registerService(instance);
        } catch (Exception e) {
            throw new RuntimeException(metaData + "注册失败");
        }
    }

    @Override
    public List<ServiceMetadata> fetchServiceList(String serviceName) throws Exception {
        return discovery.queryForInstances(serviceName).stream().map(ServiceInstance::getPayload).toList();
    }
}

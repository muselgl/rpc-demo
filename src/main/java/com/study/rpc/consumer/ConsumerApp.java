package com.study.rpc.consumer;

import com.study.rpc.api.Add;
import com.study.rpc.register.RegistryConfig;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.TimeUnit;

/**
 * @author liuguoliang
 */
@Slf4j
public class ConsumerApp {

    public static void main(String[] args) throws Exception {
        RegistryConfig config = new RegistryConfig();
        config.setConnectString("127.0.0.1:2181");
        config.setRegistryType("zookeeper");
        ConsumerProperties properties = new ConsumerProperties();
        properties.setConfig(config);
        ConsumerProxyFactory factory = new ConsumerProxyFactory(properties);
        Add consumer = factory.createConsumerProxy(Add.class);
        consumer.add(1,2);
/*        while (true){
            // 测试多次调用 - 验证连接复用
            *//*TimeUnit.SECONDS.sleep(1);
            System.out.println("第1次调用: " + consumer.add(1, 3));*//*
        }*/

    }

}

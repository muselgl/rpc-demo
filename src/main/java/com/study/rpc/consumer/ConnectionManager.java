package com.study.rpc.consumer;


import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 连接管理器
 * @author liuguoliang
 */
public class ConnectionManager {

    private final Map<String, ChannelWrapper> channelTable = new ConcurrentHashMap<>();

    private final Bootstrap bootstrap;

    public ConnectionManager(Bootstrap bootstrap) {
        this.bootstrap = bootstrap;
    }


    public Channel getChannel(String host,int port){
        String key = host + ":" + port;
        ChannelWrapper channelWrapper = channelTable.computeIfAbsent(key, (k) -> {
            try {
                Channel channel = bootstrap.connect(host, port).sync().channel();
                channel.closeFuture().addListener(f -> {
                    channelTable.remove(k);
                });
                return new ChannelWrapper(channel);
            } catch (InterruptedException e) {
                return new ChannelWrapper(null);
            }
        });
        Channel channel = channelWrapper.channel;
        if (channel==null||!channel.isActive()){
            channelTable.remove(key);
        }
        return channel;
    }
    public static class ChannelWrapper{
        final Channel channel;

        public ChannelWrapper(Channel channel) {
            this.channel = channel;
        }
    }
}

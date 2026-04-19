package com.study.rpc.handler;

import com.study.rpc.message.Request;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import io.netty.util.AttributeKey;
import lombok.Data;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * @author liuguoliang
 */
public class TrafficRecordHandler extends ChannelDuplexHandler {

    private static final AttributeKey<TrafficRecord> RECORD_ATTRIBUTE_KEY = AttributeKey.valueOf("recordAttributeKey");
    private TrafficRecord trafficRecord;
    @Override
    public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
        if (msg instanceof ByteBuf byteBuf){
            TrafficRecord record = ctx.channel().attr(RECORD_ATTRIBUTE_KEY).get();
            record.upload.addAndGet(byteBuf.readableBytes());
        }
        ctx.write(msg, promise);
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        if (msg instanceof ByteBuf byteBuf){
            TrafficRecord record = ctx.channel().attr(RECORD_ATTRIBUTE_KEY).get();
            record.download.addAndGet(byteBuf.readableBytes());
        }
        ctx.fireChannelRead(msg);
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        trafficRecord = new TrafficRecord();
        ctx.channel().eventLoop().scheduleAtFixedRate(()->{
            System.out.printf("上行流量是：%d,下行流量是：%d %n",trafficRecord.getUpload().get(),
                    trafficRecord.download.get());
        },5,5, TimeUnit.SECONDS);
        ctx.channel().attr(RECORD_ATTRIBUTE_KEY).set(trafficRecord);
        ctx.fireChannelActive();
    }

    @Data
    public static class TrafficRecord{
        AtomicLong upload = new AtomicLong();
        AtomicLong download = new AtomicLong();
    }
}

package com.study.rpc.codec;

import com.alibaba.fastjson2.JSONObject;
import com.study.rpc.message.Message;
import com.study.rpc.message.Request;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;

import java.nio.charset.StandardCharsets;

/**
 * @author liuguoliang
 */
public class RequestEncoder extends MessageToByteEncoder<Request> {

    @Override
    protected void encode(ChannelHandlerContext ctx, Request msg, ByteBuf out) throws Exception {
        // 长度
        // 魔术
        // 消息类型
        // body
        byte[] magic = Message.MAGIC;
        byte request = Message.MessageType.REQUEST.getCode();
        byte[] body = serializeRequest(msg);
        int length = magic.length + Byte.BYTES + body.length;
        out.writeInt(length);
        out.writeBytes(magic);
        out.writeByte(request);
        out.writeBytes(body);
    }

    private byte[] serializeRequest(Request msg) {
        return JSONObject.toJSONString(msg).getBytes(StandardCharsets.UTF_8);
    }
}

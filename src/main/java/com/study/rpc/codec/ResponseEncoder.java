package com.study.rpc.codec;

import com.alibaba.fastjson2.JSONObject;
import com.study.rpc.message.Message;
import com.study.rpc.message.Response;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;

import java.nio.charset.StandardCharsets;

/**
 * @author liuguoliang
 */
public class ResponseEncoder extends MessageToByteEncoder<Response>{

    @Override
    protected void encode(ChannelHandlerContext ctx, Response msg, ByteBuf out) throws Exception {
        // 长度
        // 魔术
        // 消息类型
        // body
        byte[] logic = Message.MAGIC;
        byte request = Message.MessageType.RESPONSE.getCode();
        byte[] body = serializeRequest(msg);
        int length = logic.length + Byte.BYTES + body.length;
        out.writeInt(length);
        out.writeBytes(logic);
        out.writeByte(request);
        out.writeBytes(body);
    }

    private byte[] serializeRequest(Response msg) {
        return JSONObject.toJSONString(msg).getBytes(StandardCharsets.UTF_8);
    }

}

package com.study.rpc.codec;

import com.study.rpc.compress.Compression;
import com.study.rpc.compress.CompressionManager;
import com.study.rpc.exception.RpcException;
import com.study.rpc.message.Message;
import com.study.rpc.serialize.Serializer;
import com.study.rpc.serialize.SerializerManager;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.LengthFieldBasedFrameDecoder;
import io.netty.util.AttributeKey;

import java.util.Arrays;

/**
 * @author liuguoliang
 */
public class SSDecoder extends LengthFieldBasedFrameDecoder {
    public SSDecoder() {
        super(1024 * 1024, 0, Integer.BYTES, 0, Integer.BYTES);
    }

    public static final AttributeKey<SerializerManager> SERIALIZER_MANAGER_KEY = AttributeKey.valueOf("serializerManagerKey");
    public static final AttributeKey<CompressionManager> COMPRESSION_MANAGER_KEY = AttributeKey.valueOf("compressManagerKey");


    private volatile SerializerManager serializerManager;
    private volatile CompressionManager compressionManager;

    @Override
    protected Object decode(ChannelHandlerContext ctx, ByteBuf in) throws Exception {
        initIfNecessary(ctx);
        /**
         * ByteBuf(直接内存) 引用计数，拿到一次buf，引用次数+1
         * 最后需要进行release
         * jvm gc 用的是可达性分析，因为会产出 a --> b ,b --> a,导致引用计数无法归为0
         */
        ByteBuf frame = (ByteBuf) super.decode(ctx, in);
        if (frame == null) {
            return null;
        }
        try {
            byte[] logic = new byte[Message.MAGIC.length];
            frame.readBytes(logic);
            if (!Arrays.equals(logic, Message.MAGIC)) {
                throw new RuntimeException("魔数错误，当前消息类型不支持");
            }
            byte messageType = frame.readByte();
            short version = frame.readShort();
            Byte serializeAndCompress = frame.readByte();
            Compression compression = compressionManager.getCompression(serializeAndCompress & 0b00001111);
            if (compression ==null){
                throw new RpcException("没有支持的压缩器");
            }
            Serializer serializer = serializerManager.getSerializer((serializeAndCompress&0b11110000)>>>4);
            if (serializer==null){
                throw new RpcException("没有支持的序列化器");
            }
            byte[] body = new byte[frame.readableBytes()];
            frame.readBytes(body);
            body = compression.decompress(body);
            Message.MessageType type = Message.MessageType.ofCode(messageType);
            if (type == null){
                throw new IllegalArgumentException("不支持的消息类型");
            }
            return serializer.deserialize(body,type.getMessageClass());
        } finally {
            frame.release();
        }
    }

    private void initIfNecessary(ChannelHandlerContext ctx) {
        if (serializerManager != null && compressionManager != null) {
            return;
        }
        serializerManager = ctx.channel().attr(SERIALIZER_MANAGER_KEY).get();
        compressionManager = ctx.channel().attr(COMPRESSION_MANAGER_KEY).get();

        if (serializerManager == null) {
            throw new RpcException("解码器缺少序列化配置");
        }
        if (compressionManager == null) {
            throw new RpcException("解码器缺少压缩配置");
        }
    }
}

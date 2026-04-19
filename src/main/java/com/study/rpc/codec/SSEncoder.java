package com.study.rpc.codec;

import com.study.rpc.compress.Compression;
import com.study.rpc.compress.CompressionManager;
import com.study.rpc.exception.RpcException;
import com.study.rpc.message.Message;
import com.study.rpc.serialize.Serializer;
import com.study.rpc.serialize.SerializerManager;
import com.study.rpc.version.Version;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;
import io.netty.util.AttributeKey;
import lombok.extern.slf4j.Slf4j;


/**
 * @author liuguoliang
 */
@Slf4j
public class SSEncoder extends MessageToByteEncoder<Object> {

    public static final AttributeKey<String> SERIALIZE_KEY = AttributeKey.valueOf("serializeKey");
    public static final AttributeKey<SerializerManager> SERIALIZER_MANAGER_KEY = AttributeKey.valueOf("serializerManagerKey");
    public static final AttributeKey<String> COMPRESSION_KEY = AttributeKey.valueOf("compressKey");
    public static final AttributeKey<CompressionManager> COMPRESSION_MANAGER_KEY = AttributeKey.valueOf("compressManagerKey");


    private volatile Serializer defaultSerializer;
    private volatile Compression defaultCompression;
    private volatile int defaultSerializeAndCompression;

    @Override
    protected void encode(ChannelHandlerContext ctx, Object msg, ByteBuf out) throws Exception {
        initIfNecessary(ctx);
        Message.MessageType messageType = Message.MessageType.ofClass(msg.getClass());
        if (messageType == null) {
            log.warn("{} 这个类不支持序列化，无法发送", msg.getClass().getName());
            return;
        }
        byte[] magic = Message.MAGIC;
        int messageCode = messageType.getCode();
        short version = Version.V1.getCode();
        byte[] body = defaultSerializer.serialize(msg);
        int finalSAC = defaultSerializeAndCompression;
        // 根据传输数据的大小判断是否进行压缩
        if (body.length>256){
            body = defaultCompression.compress(body);
        }else {
            finalSAC &=(byte)0b11110000;
        }
        int length = Short.BYTES + Byte.BYTES * 2 + magic.length + body.length;
        out.writeInt(length);
        out.writeBytes(magic);
        out.writeByte(messageCode);
        out.writeShort(version);
        // 序列化和压缩算法
        out.writeByte(finalSAC);
        out.writeBytes(body);

    }

    private void initIfNecessary(ChannelHandlerContext ctx) {
        if (defaultSerializer != null && defaultCompression != null) {
            return;
        }
        String serializeKey = ctx.channel().attr(SERIALIZE_KEY).get();
        SerializerManager serializerManager = ctx.channel().attr(SERIALIZER_MANAGER_KEY).get();
        if (serializeKey == null || serializerManager == null) {
            throw new RpcException("编码器缺少序列化配置");
        }
        defaultSerializer = serializerManager.getSerializer(serializeKey);

        String compressionKey = ctx.channel().attr(COMPRESSION_KEY).get();
        CompressionManager compressionManager = ctx.channel().attr(COMPRESSION_MANAGER_KEY).get();
        if (compressionKey == null || compressionManager == null) {
            throw new RpcException("编码器缺少压缩配置");
        }
        defaultCompression = compressionManager.getCompression(compressionKey);

        if (defaultSerializer == null) {
            throw new RpcException("不存在默认的序列化器");
        }
        if (defaultCompression == null) {
            throw new RpcException("不存在默认的压缩器");
        }
        defaultSerializeAndCompression = (defaultSerializer.code() << 4) | defaultCompression.code();
    }
}

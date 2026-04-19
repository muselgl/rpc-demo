package com.study.rpc.message;

import com.study.rpc.exception.RpcException;
import lombok.Data;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * @author liuguoliang
 */
@Data
public class Message {
    public static byte[] MAGIC = "生生".getBytes(StandardCharsets.UTF_8);

    //消息长度
    private int length;
    //魔术
    private byte[] magic;
    //版本
    private short version;
    //压缩算法和序列化方式
    private byte serializeAndCompression;
    //消息类型
    private byte messageType;
    //请求体
    private String body;
    public enum MessageType{
        REQUEST(0,Request.class),
        RESPONSE(1,Response.class),
        HEARTBEAT_REQUEST(2,HeartbeatRequest.class),
        HEARTBEAT_RESPONSE(3,HeartbeatResponse.class);

        private static final Map<Class<?>,MessageType> CLASS_CACHE = new HashMap<>();
        private static final Map<Byte,MessageType> CODE_CACHE = new HashMap<>();
        static {
            for (MessageType v:values()){
                if (CLASS_CACHE.put(v.messageClass,v) !=null) {
                    throw new RpcException(v + "没有唯一对应的消息类");
                }
                if (CODE_CACHE.put(v.code,v) !=null) {
                    throw new RpcException(v + "没有唯一对应的消息类");
                }
            }
        }
        private final byte code;
        private final Class<?> messageClass;

        public byte getCode() {
            return code;
        }

        public Class<?> getMessageClass() {
            return messageClass;
        }

        MessageType(int code, Class<?> messageClass){
            this.code = (byte) code;
            this.messageClass = messageClass;
        }

        public static MessageType ofClass(Class<?> messageClass){
           return CLASS_CACHE.get(messageClass);
        }

        public static MessageType ofCode(Byte code){
            return CODE_CACHE.get(code);
        }

    }
}

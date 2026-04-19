package com.study.rpc.serialize;

import com.study.rpc.spi.Extension;

/**
 * 序列化接口，实现序列化和反序列化
 */
public interface Serializer extends Extension {
    byte[] serialize(Object o);

    <T> T deserialize(byte[] data,Class<T> clazz);

}

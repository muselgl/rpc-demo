package com.study.rpc.serialize;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONReader;

import java.nio.charset.StandardCharsets;

/**
 * @author liuguoliang
 */
public class JsonSerializer implements Serializer{
    @Override
    public byte[] serialize(Object o) {
        if (o == null) {
            return new byte[0];
        }
        return JSON.toJSONBytes(o);
    }

    @Override
    public <T> T deserialize(byte[] data, Class<T> clazz) {
        if (data == null || data.length == 0) {
            return null;
        }
        String jsonStr = new String(data, StandardCharsets.UTF_8);
        return JSON.parseObject(jsonStr, clazz, JSONReader.Feature.SupportClassForName);
    }

    @Override
    public String getName() {
        return "json";
    }

    @Override
    public int code() {
        return 0;
    }
}

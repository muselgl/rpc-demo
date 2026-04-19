package com.study.rpc.serialize;

import java.util.*;

/**
 * @author liuguoliang
 */
public class SerializerManager {
    private final Map<Integer, Serializer> codeMap = new HashMap<>();
    private final Map<String, Serializer> nameMap = new HashMap<>();
    public SerializerManager() {
        init();
    }

    public Serializer getSerializer(int code) {
        return codeMap.get(code);
    }
    public Serializer getSerializer(String name) {
        return nameMap.get(name.toUpperCase(Locale.ROOT));
    }

    private void init() {
        ServiceLoader<Serializer> serializerServiceLoader = ServiceLoader.load(Serializer.class);
        for (Serializer serializer : serializerServiceLoader){
            if (serializer.code()>=16){
                throw new RuntimeException("序列化器的code超过15");
            }
            if (codeMap.put(serializer.code(),serializer)!=null) {
                throw new RuntimeException("序列化器的"+serializer.code()+"code重复");
            }
            if (nameMap.put(serializer.getName().toUpperCase(Locale.ROOT),serializer)!=null) {
                codeMap.remove(serializer.code());
                throw new RuntimeException("序列化器的"+serializer.getName()+"名字重复");
            }
        }
    }
}

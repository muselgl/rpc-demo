package com.study.rpc.compress;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.ServiceLoader;

/**
 * @author liuguoliang
 */
public class CompressionManager {
    private final Map<Integer, Compression> codeMap = new HashMap<>();
    private final Map<String, Compression> nameMap = new HashMap<>();

    public CompressionManager() {
        init();
    }

    public Compression getCompression(int code) {
        return codeMap.get(code);
    }

    public Compression getCompression(String name) {
        return nameMap.get(name.toUpperCase(Locale.ROOT));
    }

    private void init() {
        ServiceLoader<Compression> serviceLoader = ServiceLoader.load(Compression.class);
        for (Compression compression:serviceLoader){
            if (compression.code()>=16){
                throw new RuntimeException("压缩器的code超过15");
            }
            if (codeMap.put(compression.code(),compression)!=null) {
                throw new RuntimeException("序列化器的"+compression.code()+"code重复");
            }
            if (nameMap.put(compression.getName().toUpperCase(Locale.ROOT),compression)!=null) {
                codeMap.remove(compression.code());
                throw new RuntimeException("序列化器的"+compression.getName()+"名字重复");
            }
        }
    }
}

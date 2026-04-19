package com.study.rpc.compress;

import com.study.rpc.spi.Spi;

/**
 * @author liuguoliang
 */
public class NoneCompression implements Compression {
    @Override
    public byte[] compress(byte[] data) {
        return data;
    }

    @Override
    public byte[] decompress(byte[] compressData) {
        return compressData;
    }

    @Override
    public String getName() {
        return "none";
    }

    @Override
    public int code() {
        return 0;
    }
}

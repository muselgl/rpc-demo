package com.study.rpc.compress;

import com.study.rpc.spi.Extension;

/**
 * @author liuguoliang
 */
public interface Compression extends Extension {
    byte[] compress(byte[] data);

    byte[] decompress(byte[] compressData);
}

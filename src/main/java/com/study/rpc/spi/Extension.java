package com.study.rpc.spi;

/**
 * @author liuguoliang
 */
public interface Extension {
    String getName();
    default int code(){
        return -1;
    }
}

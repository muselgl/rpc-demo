package com.study.rpc.version;

/**
 * @author liuguoliang
 */
public enum Version {
    V1(0);
    private final short code;
    Version(int code){
        this.code = (short) code;
    }

    public short getCode() {
        return code;
    }
}

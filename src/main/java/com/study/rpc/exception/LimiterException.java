package com.study.rpc.exception;

/**
 * @author liuguoliang
 */
public class LimiterException extends RpcException{
    public LimiterException(String message) {
        super(message);
    }
}

package com.study.rpc.limit;

/**
 * 限流器
 * 限流分为两大类，速率限流和并发限流
 * @author liuguoliang
 */
public interface Limiter {
    boolean tryAcquire();

    default void release(){
        release(1);
    };

    void release(int permits);
}

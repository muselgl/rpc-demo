package com.study.rpc.api;

import com.study.rpc.fallback.RpcFallBack;

/**
 * @author liuguoliang
 */
@RpcFallBack(AddImpl.class)
public interface Add {
    int add(int a,int b);
}

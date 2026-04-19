package com.study.rpc.provider;

import com.study.rpc.api.Add;

/**
 * @author liuguoliang
 */
public class AddImpl implements Add {
    @Override
    public int add(int a, int b) {
        return a+b;
    }
}

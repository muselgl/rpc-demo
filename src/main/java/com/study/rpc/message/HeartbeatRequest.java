package com.study.rpc.message;

import lombok.Data;

import java.io.Serializable;

/**
 * @author liuguoliang
 */
@Data
public class HeartbeatRequest implements Serializable {
    // client ==> server 发送之间的响应时间
    private final long requestTime = System.currentTimeMillis();
}

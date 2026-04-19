package com.study.rpc.message;

import lombok.Data;

import java.io.Serializable;

/**
 * @author liuguoliang
 */
@Data
public class HeartbeatResponse implements Serializable {
    private final long requestTime;
}

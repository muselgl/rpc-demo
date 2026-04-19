package com.study.rpc.retry;

import com.study.rpc.message.Response;

/**
 * @author liuguoliang
 */
public interface RetryPolicy {
    Response retry(RetryContext retryContext) throws Exception;
}

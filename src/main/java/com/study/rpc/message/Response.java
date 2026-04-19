package com.study.rpc.message;

import lombok.Data;

import java.util.LinkedList;
import java.util.List;

/**
 * @author liuguoliang
 */
@Data
public class Response {
    // 请求ID，用于匹配对应的请求
    private int requestId;
    private Object result;
    private int code;
    private String errorMessage;

    public static Response fail(String errorMessage,int requestId){
        Response response = new Response();
        response.requestId = requestId;
        response.setCode(400);
        response.setErrorMessage(errorMessage);
        return response;
    }

    public static Response success(Object result,int requestId){
        Response response = new Response();
        response.requestId = requestId;
        response.code = 200;
        response.result = result;
        return response;
    }
}

package com.lunorin.exception;

//业务异常，携带接口约定的业务状态码
public class BizException extends RuntimeException {
    private final Integer code;

    public BizException(Integer code, String message) {
        super(message);
        this.code = code;
    }

    public Integer getCode() {
        return code;
    }

    //参数错误
    public static BizException badRequest(String message) {
        return new BizException(40001, message);
    }

    //未登录或 Token 无效
    public static BizException unauthorized(String message) {
        return new BizException(40101, message);
    }

    //无权限访问
    public static BizException forbidden(String message) {
        return new BizException(40301, message);
    }

    //资源不存在
    public static BizException notFound(String message) {
        return new BizException(40401, message);
    }

    //数据冲突
    public static BizException conflict(String message) {
        return new BizException(40901, message);
    }

    //服务器内部错误
    public static BizException serverError(String message) {
        return new BizException(50000, message);
    }
}
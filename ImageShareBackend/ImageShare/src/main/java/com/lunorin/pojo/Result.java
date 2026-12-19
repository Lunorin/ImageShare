package com.lunorin.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

//统一响应结果
@NoArgsConstructor
@AllArgsConstructor
@Data
public class Result<T> {
    private Integer code;//业务状态码 0-成功
    private String message;//提示信息
    private T data;//响应数据

    //快速返回操作成功响应结果(带响应数据)
    public static <E> Result<E> success(E data) {
        return new Result<>(0, "success", data);
    }

    //快速返回操作成功响应结果
    public static Result<Void> success() {
        return new Result<>(0, "success", null);
    }

    //快速返回失败响应结果
    public static <E> Result<E> error(Integer code, String message) {
        return new Result<>(code, message, null);
    }
}
package com.lunorin.pojo;

import lombok.Data;

//注册分享者请求体
@Data
public class RegisterRequest {
    private String username;
    private String password;
    private String displayName;
    private String email;
    private String bio;
}
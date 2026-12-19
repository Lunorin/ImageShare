package com.lunorin.pojo;

import lombok.Data;

//创建标注者账户请求体
@Data
public class CreateAnnotatorRequest {
    private String username;
    private String password;
    private String displayName;
    private String email;
}
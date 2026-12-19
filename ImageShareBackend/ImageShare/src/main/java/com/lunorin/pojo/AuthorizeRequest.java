package com.lunorin.pojo;

import lombok.Data;

//授权/停用用户请求体
@Data
public class AuthorizeRequest {
    private Boolean authorized;
}
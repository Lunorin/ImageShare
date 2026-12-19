package com.lunorin.pojo;

import lombok.Data;

//添加解释性标注请求体
@Data
public class AnnotationRequest {
    private String content;
    private String angle;
}
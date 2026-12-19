package com.lunorin.vo;

import lombok.Data;

import java.time.LocalDateTime;

//标注列表展示数据（含标注者显示名）
@Data
public class AnnotationView {
    private Long id;
    private Long imageId;
    private Long annotatorId;
    private String content;
    private String angle;
    private String annotatorDisplayName;
    private LocalDateTime createdAt;
}
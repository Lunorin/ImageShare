package com.lunorin.pojo;

import lombok.Data;

//上传图像时 metadata 数组中的单项
@Data
public class UploadMetadata {
    private String description;
    private String annotationMode;
    private Long paidAnnotatorId;
    private String deadline;
}
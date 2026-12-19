package com.lunorin.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

//图像表实体
@Data
@TableName("images")
public class Image {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long sharerId;
    private String filePath;
    private String originalName;
    private String mimeType;
    private Long fileSize;
    private String description;
    private String annotationMode;
    private Long paidAnnotatorId;
    private LocalDateTime deadline;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
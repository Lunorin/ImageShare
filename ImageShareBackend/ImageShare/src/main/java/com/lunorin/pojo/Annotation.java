package com.lunorin.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

//图像解释性标注实体
@Data
@TableName("annotations")
public class Annotation {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long imageId;
    private Long annotatorId;
    private String content;
    private String angle;
    private LocalDateTime createdAt;
}
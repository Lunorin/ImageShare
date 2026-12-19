package com.lunorin.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

//系统数据备份记录实体
@Data
@TableName("backup_records")
public class BackupRecord {
    @TableId(type = IdType.INPUT)
    private String id;
    private String status;
    private String size;
    private String filePath;
    private String remark;
    private LocalDateTime createdAt;
}
package com.lunorin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lunorin.pojo.BackupRecord;
import org.apache.ibatis.annotations.Mapper;

//备份记录数据访问
@Mapper
public interface BackupRecordMapper extends BaseMapper<BackupRecord> {
}
package com.lunorin.service;

import com.lunorin.vo.PageResult;

import java.util.Map;

//数据备份业务
public interface BackupService {

    //执行一次全量备份
    Map<String, Object> executeBackup();

    //分页查询备份记录
    PageResult<Map<String, Object>> listBackups(int page, int size);
}
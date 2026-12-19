package com.lunorin.service;

import com.lunorin.pojo.CreateAnnotatorRequest;
import com.lunorin.vo.PageResult;

import java.util.Map;

//管理员用户管理业务
public interface AdminService {

    //分页查询用户列表
    PageResult<Map<String, Object>> listUsers(String role, String status, int page, int size);

    //创建标注者账户
    Map<String, Object> createAnnotator(CreateAnnotatorRequest request);

    //授权或停用用户
    Map<String, Object> authorize(Long userId, Boolean authorized);
}
package com.lunorin.service.impl;

import com.lunorin.exception.BizException;
import com.lunorin.mapper.UserMapper;
import com.lunorin.pojo.CreateAnnotatorRequest;
import com.lunorin.pojo.User;
import com.lunorin.service.AdminService;
import com.lunorin.utils.ValidateUtil;
import com.lunorin.vo.PageResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

//管理员用户管理业务实现
@Service
public class AdminServiceImpl implements AdminService {
    @Autowired
    private UserMapper userMapper;

    //按角色与状态筛选用户并分页
    @Override
    public PageResult<Map<String, Object>> listUsers(String role, String status, int page, int size) {
        ValidateUtil.validatePage(page, size);
        String roleFilter = ValidateUtil.trimToNull(role);
        if (roleFilter != null && !"sharer".equals(roleFilter)
                && !"annotator".equals(roleFilter) && !"admin".equals(roleFilter)) {
            throw BizException.badRequest("角色参数错误");
        }
        Boolean authorized = parseStatus(status);
        int offset = (page - 1) * size;
        List<User> users = userMapper.selectUserPage(roleFilter, authorized, offset, size);
        long total = userMapper.countUserPage(roleFilter, authorized);

        List<Map<String, Object>> list = new ArrayList<>();
        for (User user : users) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", user.getId());
            item.put("username", user.getUsername());
            item.put("displayName", user.getDisplayName());
            item.put("role", user.getRole());
            item.put("authorized", user.getAuthorized());
            item.put("createdAt", user.getCreatedAt());
            list.add(item);
        }
        PageResult<Map<String, Object>> result = new PageResult<>();
        result.setList(list);
        result.setPage(page);
        result.setSize(size);
        result.setTotal(total);
        return result;
    }

    //解析状态筛选项
    private Boolean parseStatus(String status) {
        String value = ValidateUtil.trimToNull(status);
        if (value == null) {
            return null;
        }
        switch (value.toLowerCase()) {
            case "authorized":
            case "enabled":
            case "active":
            case "true":
            case "1":
                return true;
            case "disabled":
            case "unauthorized":
            case "false":
            case "0":
                return false;
            default:
                throw BizException.badRequest("状态参数错误");
        }
    }

    //创建默认已授权的标注者账户
    @Override
    public Map<String, Object> createAnnotator(CreateAnnotatorRequest request) {
        if (request == null) {
            throw BizException.badRequest("请求参数错误");
        }
        ValidateUtil.validateAccount(request.getUsername(), request.getPassword(),
                request.getDisplayName(), request.getEmail());
        String username = request.getUsername().trim();
        if (userMapper.findByUsername(username) != null) {
            throw BizException.conflict("用户名已存在");
        }
        String email = ValidateUtil.trimToNull(request.getEmail());
        if (email != null && userMapper.findByEmail(email) != null) {
            throw BizException.conflict("邮箱已被使用");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(request.getPassword());
        user.setDisplayName(request.getDisplayName().trim());
        user.setEmail(email);
        user.setRole("annotator");
        user.setAuthorized(true);
        LocalDateTime now = LocalDateTime.now();
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        userMapper.insert(user);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("role", user.getRole());
        data.put("authorized", user.getAuthorized());
        return data;
    }

    //更新标注者账户的授权状态
    @Override
    public Map<String, Object> authorize(Long userId, Boolean authorized) {
        if (userId == null) {
            throw BizException.badRequest("用户ID不能为空");
        }
        if (authorized == null) {
            throw BizException.badRequest("授权状态不能为空");
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.notFound("用户不存在");
        }
        if (!"annotator".equals(user.getRole())) {
            throw BizException.badRequest("仅可操作标注者账户");
        }
        user.setAuthorized(authorized);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.getId());
        data.put("authorized", user.getAuthorized());
        return data;
    }
}
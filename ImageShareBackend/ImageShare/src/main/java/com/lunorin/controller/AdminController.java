package com.lunorin.controller;

import com.lunorin.annotation.RequireRole;
import com.lunorin.exception.BizException;
import com.lunorin.pojo.AuthorizeRequest;
import com.lunorin.pojo.CreateAnnotatorRequest;
import com.lunorin.pojo.Result;
import com.lunorin.service.AdminService;
import com.lunorin.service.BackupService;
import com.lunorin.vo.PageResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

//管理员接口
@RestController
@RequestMapping("/admin")
@RequireRole("admin")
public class AdminController {
    @Autowired
    private AdminService adminService;
    @Autowired
    private BackupService backupService;

    //分页查询用户列表
    @GetMapping("/users")
    public Result<PageResult<Map<String, Object>>> users(@RequestParam(required = false) String role,
                                                         @RequestParam(required = false) String status,
                                                         @RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "10") int size) {
        return Result.success(adminService.listUsers(role, status, page, size));
    }

    //创建标注者账户
    @PostMapping("/users/annotator")
    public Result<Map<String, Object>> createAnnotator(@RequestBody CreateAnnotatorRequest request) {
        return Result.success(adminService.createAnnotator(request));
    }

    //授权或停用用户
    @PutMapping("/users/{id}/authorize")
    public Result<Map<String, Object>> authorize(@PathVariable("id") Long id,
                                                 @RequestBody AuthorizeRequest request) {
        if (request == null) {
            throw BizException.badRequest("授权状态不能为空");
        }
        return Result.success(adminService.authorize(id, request.getAuthorized()));
    }

    //执行全量备份
    @PostMapping("/backup")
    public Result<Map<String, Object>> backup() {
        return Result.success(backupService.executeBackup());
    }

    //分页查询备份记录
    @GetMapping("/backups")
    public Result<PageResult<Map<String, Object>>> backups(@RequestParam(defaultValue = "1") int page,
                                                           @RequestParam(defaultValue = "10") int size) {
        return Result.success(backupService.listBackups(page, size));
    }
}
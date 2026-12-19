package com.lunorin.controller;

import com.lunorin.annotation.RequireRole;
import com.lunorin.interceptor.AuthInterceptor;
import com.lunorin.pojo.Result;
import com.lunorin.service.ImageService;
import com.lunorin.vo.PageResult;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

//图像标注者接口
@RestController
@RequestMapping("/annotator")
@RequireRole("annotator")
public class AnnotatorController {
    @Autowired
    private ImageService imageService;

    //我的标注任务列表
    @GetMapping("/tasks")
    public Result<PageResult<Map<String, Object>>> tasks(@RequestParam(required = false) String status,
                                                         @RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "10") int size,
                                                         HttpServletRequest request) {
        return Result.success(imageService.listAnnotatorTasks(
                AuthInterceptor.currentUser(request), status, page, size));
    }

    //任务详情
    @GetMapping("/tasks/{imageId}")
    public Result<Map<String, Object>> taskDetail(@PathVariable("imageId") Long imageId,
                                                  HttpServletRequest request) {
        return Result.success(imageService.getAnnotatorTaskDetail(
                AuthInterceptor.currentUser(request), imageId));
    }
}
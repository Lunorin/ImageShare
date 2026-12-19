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

//图像分享者接口
@RestController
@RequestMapping("/sharer")
@RequireRole("sharer")
public class SharerController {
    @Autowired
    private ImageService imageService;

    //我上传的图像列表
    @GetMapping("/images")
    public Result<PageResult<Map<String, Object>>> myImages(@RequestParam(required = false) String status,
                                                            @RequestParam(defaultValue = "1") int page,
                                                            @RequestParam(defaultValue = "10") int size,
                                                            HttpServletRequest request) {
        return Result.success(imageService.listSharerImages(
                AuthInterceptor.currentUser(request), status, page, size));
    }

    //查看自己图像详情
    @GetMapping("/images/{imageId}")
    public Result<Map<String, Object>> imageDetail(@PathVariable("imageId") Long imageId,
                                                   HttpServletRequest request) {
        return Result.success(imageService.getSharerImageDetail(
                AuthInterceptor.currentUser(request), imageId));
    }
}
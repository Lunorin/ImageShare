package com.lunorin.controller;

import com.lunorin.pojo.Result;
import com.lunorin.service.ImageService;
import com.lunorin.vo.PageResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

//公共查询接口，允许匿名访问
@RestController
@RequestMapping("/public")
public class PublicController {
    @Autowired
    private ImageService imageService;

    //公共图像列表与搜索
    @GetMapping("/images")
    public Result<PageResult<Map<String, Object>>> images(@RequestParam(required = false) String keyword,
                                                          @RequestParam(defaultValue = "1") int page,
                                                          @RequestParam(defaultValue = "10") int size) {
        return Result.success(imageService.listPublicImages(keyword, page, size));
    }

    //公共图像详情
    @GetMapping("/images/{imageId}")
    public Result<Map<String, Object>> imageDetail(@PathVariable("imageId") Long imageId) {
        return Result.success(imageService.getPublicImageDetail(imageId));
    }
}
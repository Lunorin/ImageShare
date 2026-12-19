package com.lunorin.controller;

import com.lunorin.annotation.RequireRole;
import com.lunorin.interceptor.AuthInterceptor;
import com.lunorin.pojo.AnnotationRequest;
import com.lunorin.pojo.Result;
import com.lunorin.service.ImageService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

//图像上传与标注接口
@RestController
@RequestMapping("/images")
public class ImageController {
    @Autowired
    private ImageService imageService;

    //分享者上传图像
    @PostMapping("/upload")
    @RequireRole("sharer")
    public Result<Map<String, Object>> upload(@RequestParam("files") MultipartFile[] files,
                                              @RequestParam("metadata") String metadata,
                                              HttpServletRequest request) {
        List<MultipartFile> fileList = Arrays.asList(files);
        return Result.success(imageService.uploadImages(
                AuthInterceptor.currentUser(request), fileList, metadata));
    }

    //标注者添加解释性标注
    @PostMapping("/{imageId}/annotations")
    @RequireRole("annotator")
    public Result<Map<String, Object>> addAnnotation(@PathVariable("imageId") Long imageId,
                                                     @RequestBody AnnotationRequest annotationRequest,
                                                     HttpServletRequest request) {
        return Result.success(imageService.addAnnotation(
                AuthInterceptor.currentUser(request), imageId, annotationRequest));
    }

    //获取某图像的标注列表
    @GetMapping("/{imageId}/annotations")
    @RequireRole({"annotator", "sharer", "admin"})
    public Result<List<Map<String, Object>>> annotations(@PathVariable("imageId") Long imageId,
                                                         HttpServletRequest request) {
        return Result.success(imageService.listAnnotations(
                AuthInterceptor.currentUser(request), imageId));
    }
}
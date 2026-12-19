package com.lunorin.service;

import com.lunorin.pojo.AnnotationRequest;
import com.lunorin.pojo.User;
import com.lunorin.vo.PageResult;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

//图像分享、标注与查询业务
public interface ImageService {

    //分享者批量上传图像
    Map<String, Object> uploadImages(User sharer, List<MultipartFile> files, String metadata);

    //分享者查看自己上传的图像列表
    PageResult<Map<String, Object>> listSharerImages(User sharer, String status, int page, int size);

    //分享者查看自己图像详情
    Map<String, Object> getSharerImageDetail(User sharer, Long imageId);

    //标注者查看任务列表
    PageResult<Map<String, Object>> listAnnotatorTasks(User annotator, String status, int page, int size);

    //标注者查看任务详情
    Map<String, Object> getAnnotatorTaskDetail(User annotator, Long imageId);

    //标注者添加解释性标注
    Map<String, Object> addAnnotation(User annotator, Long imageId, AnnotationRequest request);

    //获取某图像的标注列表
    List<Map<String, Object>> listAnnotations(User user, Long imageId);

    //公共图像列表与搜索
    PageResult<Map<String, Object>> listPublicImages(String keyword, int page, int size);

    //公共图像详情
    Map<String, Object> getPublicImageDetail(Long imageId);
}
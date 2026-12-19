package com.lunorin.service;

import com.aliyun.oss.ClientException;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.model.ObjectMetadata;
import com.aliyun.oss.model.PutObjectRequest;
import com.lunorin.config.OssProperties;
import com.lunorin.exception.BizException;
import com.lunorin.utils.ValidateUtil;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

//阿里云 OSS 上传、删除与访问地址拼接
@Service
@Slf4j
public class OssStorageService {
    //数据库 file_path 字段中 OSS 对象的前缀，用于区分本地存储的历史图片
    public static final String OSS_PATH_PREFIX = "oss/";

    private final OssProperties properties;
    private OSS ossClient;

    @Autowired
    public OssStorageService(OssProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    public void init() {
        if (!properties.isEnabled()) {
            return;
        }
        if (ValidateUtil.isBlank(properties.getEndpoint())
                || ValidateUtil.isBlank(properties.getAccessKeyId())
                || ValidateUtil.isBlank(properties.getAccessKeySecret())
                || ValidateUtil.isBlank(properties.getBucketName())) {
            throw new IllegalStateException("OSS 已启用，但 endpoint、accessKeyId、accessKeySecret、bucketName 配置不完整");
        }
        ossClient = new OSSClientBuilder().build(
                properties.getEndpoint(), properties.getAccessKeyId(), properties.getAccessKeySecret());
        log.info("阿里云 OSS 已启用，bucket={}，endpoint={}", properties.getBucketName(), properties.getEndpoint());
    }

    @PreDestroy
    public void destroy() {
        if (ossClient != null) {
            ossClient.shutdown();
        }
    }

    public boolean isEnabled() {
        return properties.isEnabled() && ossClient != null;
    }

    //判断数据库中的 file_path 是否为 OSS 对象
    public boolean isOssPath(String filePath) {
        return filePath != null && filePath.startsWith(OSS_PATH_PREFIX);
    }

    //上传图像文件到 OSS，成功返回对象路径
    public String upload(MultipartFile file, String objectKey) {
        if (!isEnabled()) {
            throw new IllegalStateException("OSS 存储未启用");
        }
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentType(file.getContentType());
        metadata.setContentLength(file.getSize());
        metadata.setCacheControl("public, max-age=31536000");
        try (InputStream inputStream = file.getInputStream()) {
            PutObjectRequest request = new PutObjectRequest(
                    properties.getBucketName(), objectKey, inputStream, metadata);
            ossClient.putObject(request);
            return objectKey;
        } catch (OSSException e) {
            log.error("OSS 上传失败: code={}, message={}, requestId={}",
                    e.getErrorCode(), e.getErrorMessage(), e.getRequestId(), e);
            throw BizException.serverError("图像上传到 OSS 失败");
        } catch (ClientException e) {
            log.error("OSS 上传失败（客户端异常）", e);
            throw BizException.serverError("图像上传到 OSS 失败");
        } catch (IOException e) {
            log.error("读取上传文件失败", e);
            throw BizException.serverError("图像保存失败");
        }
    }

    //批量删除 OSS 对象，用于上传失败后的清理
    public void deleteQuietly(List<String> objectKeys) {
        if (objectKeys == null || objectKeys.isEmpty() || ossClient == null) {
            return;
        }
        for (String objectKey : objectKeys) {
            try {
                ossClient.deleteObject(properties.getBucketName(), objectKey);
            } catch (Exception e) {
                log.warn("清理 OSS 对象失败: {}", objectKey, e);
            }
        }
    }

    //根据对象路径拼接公网访问地址
    public String buildUrl(String objectKey) {
        if (ValidateUtil.isBlank(objectKey)) {
            return null;
        }
        String prefix = properties.getUrlPrefix();
        if (ValidateUtil.isBlank(prefix)) {
            String endpoint = properties.getEndpoint();
            int schemeIndex = endpoint.indexOf("://");
            if (schemeIndex >= 0) {
                endpoint = endpoint.substring(schemeIndex + 3);
            }
            endpoint = endpoint.replaceAll("/+$", "");
            prefix = "https://" + properties.getBucketName() + "." + endpoint;
        }
        return prefix.replaceAll("/+$", "") + "/" + objectKey;
    }
}

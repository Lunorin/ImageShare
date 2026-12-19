package com.lunorin.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

//阿里云 OSS 配置，对应 application.yml 中的 app.oss
@Data
@Component
@ConfigurationProperties(prefix = "app.oss")
public class OssProperties {
    //是否启用 OSS 存储；关闭时退回本地 uploads 目录
    private boolean enabled;
    //OSS 访问域名，例如 https://oss-cn-beijing.aliyuncs.com
    private String endpoint;
    private String accessKeyId;
    private String accessKeySecret;
    private String bucketName;
    //图片对外访问的地址前缀，例如 https://bucket.oss-cn-beijing.aliyuncs.com
    //不填时根据 bucketName 和 endpoint 自动拼接
    private String urlPrefix;
}

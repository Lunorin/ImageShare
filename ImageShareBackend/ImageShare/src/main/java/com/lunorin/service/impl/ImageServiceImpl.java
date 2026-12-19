package com.lunorin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lunorin.exception.BizException;
import com.lunorin.mapper.AnnotationMapper;
import com.lunorin.mapper.ImageMapper;
import com.lunorin.mapper.UserMapper;
import com.lunorin.pojo.Annotation;
import com.lunorin.pojo.AnnotationRequest;
import com.lunorin.pojo.Image;
import com.lunorin.pojo.UploadMetadata;
import com.lunorin.pojo.User;
import com.lunorin.service.ImageService;
import com.lunorin.service.OssStorageService;
import com.lunorin.utils.ValidateUtil;
import com.lunorin.vo.AnnotationView;
import com.lunorin.vo.PageResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

//图像分享、标注与查询业务实现
@Service
public class ImageServiceImpl implements ImageService {
    private static final int MAX_FILES = 10;
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024L;
    private static final List<String> IMAGE_STATUSES = Arrays.asList("pending", "assigned", "annotated", "expired");
    private static final List<String> TASK_STATUSES = Arrays.asList("pending", "done", "all");

    @Value("${app.upload-dir:uploads}")
    private String uploadDir;

    @Autowired
    private ImageMapper imageMapper;
    @Autowired
    private AnnotationMapper annotationMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private OssStorageService ossStorageService;

    //校验元数据、保存图像文件并写入图像记录
    @Override
    @Transactional
    public Map<String, Object> uploadImages(User sharer, List<MultipartFile> files, String metadataJson) {
        if (files == null || files.isEmpty()) {
            throw BizException.badRequest("请选择要上传的图像");
        }
        if (files.size() > MAX_FILES) {
            throw BizException.badRequest("单次最多上传" + MAX_FILES + "张图像");
        }
        if (ValidateUtil.isBlank(metadataJson)) {
            throw BizException.badRequest("缺少图像元数据");
        }
        List<UploadMetadata> metadataList;
        try {
            metadataList = objectMapper.readValue(metadataJson, new TypeReference<List<UploadMetadata>>() {
            });
        } catch (Exception e) {
            throw BizException.badRequest("图像元数据格式错误");
        }
        if (metadataList == null || metadataList.size() != files.size()) {
            throw BizException.badRequest("元数据数量与图像数量不一致");
        }

        List<Image> images = new ArrayList<>();
        List<String> extensions = new ArrayList<>();
        for (int i = 0; i < files.size(); i++) {
            MultipartFile file = files.get(i);
            UploadMetadata item = metadataList.get(i);
            validateMetadata(item);
            if (file == null || file.isEmpty()) {
                throw BizException.badRequest("第" + (i + 1) + "张图像为空");
            }
            if (file.getSize() > MAX_FILE_SIZE) {
                throw BizException.badRequest("第" + (i + 1) + "张图像超过10MB");
            }
            String originalName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
            String extension = extractExtension(originalName);
            if (!isImageFile(file.getContentType(), extension)) {
                throw BizException.badRequest("第" + (i + 1) + "个文件不是支持的图像格式");
            }

            Image image = new Image();
            image.setSharerId(sharer.getId());
            image.setOriginalName(originalName);
            image.setMimeType(file.getContentType());
            image.setFileSize(file.getSize());
            image.setDescription(item.getDescription().trim());
            image.setAnnotationMode(item.getAnnotationMode());
            if ("paid".equals(item.getAnnotationMode())) {
                LocalDateTime deadline = ValidateUtil.parseDateTime(item.getDeadline());
                if (deadline == null || !deadline.isAfter(LocalDateTime.now())) {
                    throw BizException.badRequest("付费标注截止时间需晚于当前时间");
                }
                User annotator = userMapper.selectById(item.getPaidAnnotatorId());
                if (annotator == null || !"annotator".equals(annotator.getRole())
                        || !Boolean.TRUE.equals(annotator.getAuthorized())) {
                    throw BizException.badRequest("指定的标注者不存在或未授权");
                }
                image.setPaidAnnotatorId(item.getPaidAnnotatorId());
                image.setDeadline(deadline);
                image.setStatus("assigned");
            } else {
                image.setStatus("pending");
            }
            LocalDateTime now = LocalDateTime.now();
            image.setCreatedAt(now);
            image.setUpdatedAt(now);
            images.add(image);
            extensions.add(extension);
        }

        Path imageDir = Paths.get(uploadDir).toAbsolutePath().normalize().resolve("images");
        List<Path> savedFiles = new ArrayList<>();
        List<String> savedOssKeys = new ArrayList<>();
        try {
            if (ossStorageService.isEnabled()) {
                //优先上传到阿里云 OSS
                String datePath = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
                for (int i = 0; i < files.size(); i++) {
                    String storedName = UUID.randomUUID().toString().replace("-", "")
                            + (extensions.get(i).isEmpty() ? "" : "." + extensions.get(i));
                    String objectKey = OssStorageService.OSS_PATH_PREFIX + "images/" + datePath + "/" + storedName;
                    ossStorageService.upload(files.get(i), objectKey);
                    savedOssKeys.add(objectKey);
                    images.get(i).setFilePath(objectKey);
                }
            } else {
                //未启用 OSS 时退回本地磁盘存储
                Files.createDirectories(imageDir);
                for (int i = 0; i < files.size(); i++) {
                    String storedName = UUID.randomUUID().toString().replace("-", "")
                            + (extensions.get(i).isEmpty() ? "" : "." + extensions.get(i));
                    Path target = imageDir.resolve(storedName);
                    files.get(i).transferTo(target.toFile());
                    savedFiles.add(target);
                    images.get(i).setFilePath("images/" + storedName);
                }
            }
            for (Image image : images) {
                imageMapper.insert(image);
            }
        } catch (RuntimeException e) {
            deleteQuietly(savedFiles);
            ossStorageService.deleteQuietly(savedOssKeys);
            throw e;
        } catch (Exception e) {
            deleteQuietly(savedFiles);
            ossStorageService.deleteQuietly(savedOssKeys);
            throw BizException.serverError("图像保存失败");
        }

        List<Map<String, Object>> resultImages = new ArrayList<>();
        for (Image image : images) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", image.getId());
            item.put("description", image.getDescription());
            item.put("annotationMode", image.getAnnotationMode());
            if ("paid".equals(image.getAnnotationMode())) {
                item.put("paidAnnotatorId", image.getPaidAnnotatorId());
                item.put("deadline", image.getDeadline());
            }
            item.put("status", image.getStatus());
            resultImages.add(item);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("images", resultImages);
        return data;
    }

    //校验单张图像的元数据
    private void validateMetadata(UploadMetadata item) {
        if (item == null) {
            throw BizException.badRequest("图像元数据不能为空");
        }
        if (ValidateUtil.isBlank(item.getDescription())) {
            throw BizException.badRequest("图像基本情况不能为空");
        }
        if (!"free".equals(item.getAnnotationMode()) && !"paid".equals(item.getAnnotationMode())) {
            throw BizException.badRequest("标注模式只能为 free 或 paid");
        }
        if ("paid".equals(item.getAnnotationMode())) {
            if (item.getPaidAnnotatorId() == null) {
                throw BizException.badRequest("付费标注必须指定标注者");
            }
            if (ValidateUtil.isBlank(item.getDeadline())) {
                throw BizException.badRequest("付费标注必须填写截止时间");
            }
        }
    }

    //提取文件扩展名
    private String extractExtension(String filename) {
        int index = filename.lastIndexOf('.');
        if (index < 0 || index == filename.length() - 1) {
            return "";
        }
        return filename.substring(index + 1).toLowerCase(Locale.ROOT);
    }

    //根据 MIME 类型或扩展名判断是否为图像
    private boolean isImageFile(String contentType, String extension) {
        if (contentType != null && contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            return true;
        }
        return Arrays.asList("jpg", "jpeg", "png", "gif", "bmp", "webp").contains(extension);
    }

    //清理上传失败时已写入磁盘的文件
    private void deleteQuietly(List<Path> files) {
        for (Path file : files) {
            try {
                Files.deleteIfExists(file);
            } catch (Exception ignored) {
            }
        }
    }

    //分页查询分享者自己上传的图像
    @Override
    public PageResult<Map<String, Object>> listSharerImages(User sharer, String status, int page, int size) {
        ValidateUtil.validatePage(page, size);
        String statusFilter = ValidateUtil.trimToNull(status);
        if (statusFilter != null && !IMAGE_STATUSES.contains(statusFilter)) {
            throw BizException.badRequest("状态参数错误");
        }
        expireOverdueImages();
        int offset = (page - 1) * size;
        List<Image> images = imageMapper.selectSharerPage(sharer.getId(), statusFilter, offset, size);
        long total = imageMapper.countSharerImages(sharer.getId(), statusFilter);

        List<Map<String, Object>> list = new ArrayList<>();
        for (Image image : images) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", image.getId());
            item.put("description", image.getDescription());
            item.put("annotationMode", image.getAnnotationMode());
            item.put("status", image.getStatus());
            item.put("annotationCount", countAnnotations(image.getId()));
            item.put("createdAt", image.getCreatedAt());
            list.add(item);
        }
        return buildPage(list, page, size, total);
    }

    //分享者查看自己图像的详情与标注列表
    @Override
    public Map<String, Object> getSharerImageDetail(User sharer, Long imageId) {
        expireOverdueImages();
        Image image = requireImage(imageId);
        if (!image.getSharerId().equals(sharer.getId())) {
            throw BizException.forbidden("无权限访问");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", image.getId());
        data.put("imageUrl", buildImageUrl(image));
        data.put("description", image.getDescription());
        data.put("annotationMode", image.getAnnotationMode());
        data.put("paidAnnotatorId", image.getPaidAnnotatorId());
        data.put("deadline", image.getDeadline());
        data.put("status", image.getStatus());
        data.put("createdAt", image.getCreatedAt());
        data.put("annotations", toAnnotationItems(annotationMapper.selectViewsByImageId(imageId)));
        return data;
    }

    //按待标注、已完成或全部筛选标注任务
    @Override
    public PageResult<Map<String, Object>> listAnnotatorTasks(User annotator, String status, int page, int size) {
        ValidateUtil.validatePage(page, size);
        String taskStatus = ValidateUtil.isBlank(status) ? "all" : status.trim();
        if (!TASK_STATUSES.contains(taskStatus)) {
            throw BizException.badRequest("状态参数错误");
        }
        expireOverdueImages();
        int offset = (page - 1) * size;
        List<Image> images;
        long total;
        if ("pending".equals(taskStatus)) {
            images = imageMapper.selectPendingTasks(annotator.getId(), offset, size);
            total = imageMapper.countPendingTasks(annotator.getId());
        } else if ("done".equals(taskStatus)) {
            images = imageMapper.selectDoneTasks(annotator.getId(), offset, size);
            total = imageMapper.countDoneTasks(annotator.getId());
        } else {
            images = imageMapper.selectAllTasks(annotator.getId(), offset, size);
            total = imageMapper.countAllTasks(annotator.getId());
        }

        Map<Long, User> sharerCache = new LinkedHashMap<>();
        List<Map<String, Object>> list = new ArrayList<>();
        for (Image image : images) {
            User sharer = sharerCache.computeIfAbsent(image.getSharerId(), id -> userMapper.selectById(id));
            Map<String, Object> sharerData = new LinkedHashMap<>();
            if (sharer != null) {
                sharerData.put("id", sharer.getId());
                sharerData.put("displayName", sharer.getDisplayName());
                sharerData.put("email", sharer.getEmail());
                sharerData.put("bio", sharer.getBio());
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("imageId", image.getId());
            item.put("imageUrl", buildImageUrl(image));
            item.put("description", image.getDescription());
            item.put("sharer", sharerData);
            item.put("annotationMode", image.getAnnotationMode());
            item.put("deadline", image.getDeadline());
            item.put("status", image.getStatus());
            item.put("annotationCount", countAnnotations(image.getId()));
            list.add(item);
        }
        return buildPage(list, page, size, total);
    }

    //标注者查看任务详情，付费任务仅指定标注者可见
    @Override
    public Map<String, Object> getAnnotatorTaskDetail(User annotator, Long imageId) {
        expireOverdueImages();
        Image image = requireImage(imageId);
        if ("paid".equals(image.getAnnotationMode()) && !image.getPaidAnnotatorId().equals(annotator.getId())) {
            throw BizException.forbidden("无权限访问");
        }
        User sharer = userMapper.selectById(image.getSharerId());
        Map<String, Object> sharerData = new LinkedHashMap<>();
        if (sharer != null) {
            sharerData.put("id", sharer.getId());
            sharerData.put("displayName", sharer.getDisplayName());
            sharerData.put("email", sharer.getEmail());
            sharerData.put("bio", sharer.getBio());
            sharerData.put("registeredAt", sharer.getCreatedAt());
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("imageId", image.getId());
        data.put("imageUrl", buildImageUrl(image));
        data.put("description", image.getDescription());
        data.put("sharer", sharerData);
        data.put("annotations", toAnnotationItems(annotationMapper.selectViewsByImageId(imageId)));
        return data;
    }

    //添加解释性标注并更新图像标注状态
    @Override
    @Transactional
    public Map<String, Object> addAnnotation(User annotator, Long imageId, AnnotationRequest request) {
        if (request == null || ValidateUtil.isBlank(request.getContent())) {
            throw BizException.badRequest("标注内容不能为空");
        }
        expireOverdueImages();
        Image image = requireImage(imageId);
        if ("paid".equals(image.getAnnotationMode())) {
            if (!image.getPaidAnnotatorId().equals(annotator.getId())) {
                throw BizException.forbidden("无权标注该图像");
            }
            if ("expired".equals(image.getStatus())) {
                throw BizException.badRequest("该标注任务已过期");
            }
        } else {
            if (!"pending".equals(image.getStatus()) && !"annotated".equals(image.getStatus())) {
                throw BizException.badRequest("当前图像不可标注");
            }
            if ("annotated".equals(image.getStatus()) && !hasAnnotated(imageId, annotator.getId())) {
                throw BizException.badRequest("该图像已完成标注");
            }
        }

        Annotation annotation = new Annotation();
        annotation.setImageId(imageId);
        annotation.setAnnotatorId(annotator.getId());
        annotation.setContent(request.getContent().trim());
        annotation.setAngle(ValidateUtil.trimToNull(request.getAngle()));
        annotation.setCreatedAt(LocalDateTime.now());
        annotationMapper.insert(annotation);

        if (!"annotated".equals(image.getStatus())) {
            image.setStatus("annotated");
            image.setUpdatedAt(LocalDateTime.now());
            imageMapper.updateById(image);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", annotation.getId());
        data.put("imageId", annotation.getImageId());
        data.put("content", annotation.getContent());
        data.put("angle", annotation.getAngle());
        data.put("annotatorId", annotation.getAnnotatorId());
        data.put("annotatorDisplayName", annotator.getDisplayName());
        data.put("createdAt", annotation.getCreatedAt());
        return data;
    }

    //获取图像标注列表，分享者仅可查看自己的图像
    @Override
    public List<Map<String, Object>> listAnnotations(User user, Long imageId) {
        Image image = requireImage(imageId);
        if ("sharer".equals(user.getRole()) && !image.getSharerId().equals(user.getId())) {
            throw BizException.forbidden("无权限访问");
        }
        return toAnnotationItems(annotationMapper.selectViewsByImageId(imageId));
    }

    //公共图像列表与搜索，返回内容不包含分享者信息
    @Override
    public PageResult<Map<String, Object>> listPublicImages(String keyword, int page, int size) {
        ValidateUtil.validatePage(page, size);
        String kw = ValidateUtil.trimToNull(keyword);
        int offset = (page - 1) * size;
        List<Image> images = imageMapper.selectPublicPage(kw, offset, size);
        long total = imageMapper.countPublicImages(kw);

        List<Map<String, Object>> list = new ArrayList<>();
        if (!images.isEmpty()) {
            List<Long> imageIds = new ArrayList<>();
            for (Image image : images) {
                imageIds.add(image.getId());
            }
            Map<Long, List<AnnotationView>> grouped = new LinkedHashMap<>();
            for (AnnotationView view : annotationMapper.selectViewsByImageIds(imageIds)) {
                grouped.computeIfAbsent(view.getImageId(), key -> new ArrayList<>()).add(view);
            }
            for (Image image : images) {
                list.add(buildPublicImage(image, grouped.getOrDefault(image.getId(), new ArrayList<>())));
            }
        }
        return buildPage(list, page, size, total);
    }

    //公共图像详情，返回内容不包含分享者信息
    @Override
    public Map<String, Object> getPublicImageDetail(Long imageId) {
        Image image = requireImage(imageId);
        return buildPublicImage(image, annotationMapper.selectViewsByImageId(imageId));
    }

    //组装公共图像数据，仅保留标注内容、角度与时间
    private Map<String, Object> buildPublicImage(Image image, List<AnnotationView> views) {
        List<Map<String, Object>> annotations = new ArrayList<>();
        for (AnnotationView view : views) {
            Map<String, Object> annotation = new LinkedHashMap<>();
            annotation.put("content", view.getContent());
            annotation.put("angle", view.getAngle());
            annotation.put("createdAt", view.getCreatedAt());
            annotations.add(annotation);
        }
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", image.getId());
        item.put("imageUrl", buildImageUrl(image));
        item.put("description", image.getDescription());
        item.put("annotations", annotations);
        return item;
    }

    //将过期未完成的付费标注任务置为已过期
    private void expireOverdueImages() {
        imageMapper.expireOverdue(LocalDateTime.now());
    }

    //查询图像，不存在时抛出 40401
    private Image requireImage(Long imageId) {
        Image image = imageMapper.selectById(imageId);
        if (image == null) {
            throw BizException.notFound("图像不存在");
        }
        return image;
    }

    //拼接图像访问地址：OSS 对象返回完整公网地址，本地历史图片仍走 /files
    private String buildImageUrl(Image image) {
        if (ValidateUtil.isBlank(image.getFilePath())) {
            return null;
        }
        if (ossStorageService.isOssPath(image.getFilePath())) {
            return ossStorageService.buildUrl(image.getFilePath());
        }
        if (image.getFilePath().startsWith("http://") || image.getFilePath().startsWith("https://")) {
            return image.getFilePath();
        }
        return "/files/" + image.getFilePath();
    }

    //统计某图像的标注数量
    private long countAnnotations(Long imageId) {
        Long count = annotationMapper.selectCount(new LambdaQueryWrapper<Annotation>()
                .eq(Annotation::getImageId, imageId));
        return count == null ? 0L : count;
    }

    //判断标注者是否已对该图像提交过标注
    private boolean hasAnnotated(Long imageId, Long annotatorId) {
        Long count = annotationMapper.selectCount(new LambdaQueryWrapper<Annotation>()
                .eq(Annotation::getImageId, imageId)
                .eq(Annotation::getAnnotatorId, annotatorId));
        return count != null && count > 0;
    }

    //组装标注列表项
    private List<Map<String, Object>> toAnnotationItems(List<AnnotationView> views) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (AnnotationView view : views) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", view.getId());
            item.put("content", view.getContent());
            item.put("angle", view.getAngle());
            item.put("annotatorDisplayName", view.getAnnotatorDisplayName());
            item.put("createdAt", view.getCreatedAt());
            list.add(item);
        }
        return list;
    }

    //分页结果组装
    private PageResult<Map<String, Object>> buildPage(List<Map<String, Object>> list, int page, int size, long total) {
        PageResult<Map<String, Object>> result = new PageResult<>();
        result.setList(list);
        result.setPage(page);
        result.setSize(size);
        result.setTotal(total);
        return result;
    }
}
package com.lunorin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lunorin.exception.BizException;
import com.lunorin.mapper.AnnotationMapper;
import com.lunorin.mapper.BackupRecordMapper;
import com.lunorin.mapper.ImageMapper;
import com.lunorin.mapper.UserMapper;
import com.lunorin.pojo.Annotation;
import com.lunorin.pojo.BackupRecord;
import com.lunorin.pojo.Image;
import com.lunorin.pojo.User;
import com.lunorin.service.BackupService;
import com.lunorin.utils.ValidateUtil;
import com.lunorin.vo.PageResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

//数据备份业务实现
@Service
@Slf4j
public class BackupServiceImpl implements BackupService {
    @Value("${app.upload-dir:uploads}")
    private String uploadDir;
    @Value("${app.backup-dir:backups}")
    private String backupDir;

    @Autowired
    private UserMapper userMapper;
    @Autowired
    private ImageMapper imageMapper;
    @Autowired
    private AnnotationMapper annotationMapper;
    @Autowired
    private BackupRecordMapper backupRecordMapper;
    @Autowired
    private ObjectMapper objectMapper;

    //将用户、图像、标注数据及图像文件打包成压缩包并记录备份结果
    @Override
    public Map<String, Object> executeBackup() {
        String backupId = "bk_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        Path backupRoot = Paths.get(backupDir).toAbsolutePath().normalize();
        Path zipPath = backupRoot.resolve(backupId + ".zip");
        String status = "success";
        String size = null;
        try {
            Files.createDirectories(backupRoot);
            List<User> users = userMapper.selectList(null);
            List<Image> images = imageMapper.selectList(null);
            List<Annotation> annotations = annotationMapper.selectList(null);
            List<BackupRecord> records = backupRecordMapper.selectList(null);

            try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipPath))) {
                writeJsonEntry(zos, "data/users.json", toBackupUsers(users));
                writeJsonEntry(zos, "data/images.json", images);
                writeJsonEntry(zos, "data/annotations.json", annotations);
                writeJsonEntry(zos, "data/backup_records.json", records);

                Path imageRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
                for (Image image : images) {
                    if (ValidateUtil.isBlank(image.getFilePath())) {
                        continue;
                    }
                    Path file = imageRoot.resolve(image.getFilePath()).normalize();
                    if (file.startsWith(imageRoot) && Files.isRegularFile(file)) {
                        zos.putNextEntry(new ZipEntry("files/" + image.getFilePath().replace("\\", "/")));
                        Files.copy(file, zos);
                        zos.closeEntry();
                    }
                }
            }
            size = formatSize(Files.size(zipPath));
        } catch (Exception e) {
            status = "failed";
            log.error("全量备份失败", e);
        }

        LocalDateTime now = LocalDateTime.now();
        BackupRecord record = new BackupRecord();
        record.setId(backupId);
        record.setStatus(status);
        record.setSize(size);
        record.setFilePath(zipPath.toString());
        record.setRemark("系统全量备份");
        record.setCreatedAt(now);
        backupRecordMapper.insert(record);
        if ("failed".equals(status)) {
            throw BizException.serverError("备份失败");
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("backupId", record.getId());
        data.put("status", record.getStatus());
        data.put("size", record.getSize());
        data.put("createdAt", record.getCreatedAt());
        return data;
    }

    //按备份时间倒序分页查询备份记录
    @Override
    public PageResult<Map<String, Object>> listBackups(int page, int size) {
        ValidateUtil.validatePage(page, size);
        int offset = (page - 1) * size;
        QueryWrapper<BackupRecord> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("created_at").orderByDesc("id").last("limit " + offset + ", " + size);
        List<BackupRecord> records = backupRecordMapper.selectList(wrapper);
        long total = backupRecordMapper.selectCount(null);

        List<Map<String, Object>> list = new ArrayList<>();
        for (BackupRecord record : records) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("backupId", record.getId());
            item.put("status", record.getStatus());
            item.put("size", record.getSize());
            item.put("createdAt", record.getCreatedAt());
            list.add(item);
        }
        PageResult<Map<String, Object>> result = new PageResult<>();
        result.setList(list);
        result.setPage(page);
        result.setSize(size);
        result.setTotal(total);
        return result;
    }

    //备份中的用户信息需要包含密码字段
    private List<Map<String, Object>> toBackupUsers(List<User> users) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (User user : users) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", user.getId());
            item.put("username", user.getUsername());
            item.put("password", user.getPassword());
            item.put("displayName", user.getDisplayName());
            item.put("email", user.getEmail());
            item.put("role", user.getRole());
            item.put("authorized", user.getAuthorized());
            item.put("bio", user.getBio());
            item.put("createdAt", user.getCreatedAt());
            list.add(item);
        }
        return list;
    }

    //向压缩包写入一个 JSON 数据文件
    private void writeJsonEntry(ZipOutputStream zos, String entryName, Object data) throws IOException {
        zos.putNextEntry(new ZipEntry(entryName));
        zos.write(objectMapper.writeValueAsBytes(data));
        zos.closeEntry();
    }

    //格式化备份文件大小
    private String formatSize(long bytes) {
        if (bytes >= 1024L * 1024 * 1024) {
            return String.format(Locale.ROOT, "%.1fGB", bytes / (1024.0 * 1024 * 1024));
        }
        if (bytes >= 1024L * 1024) {
            return String.format(Locale.ROOT, "%.1fMB", bytes / (1024.0 * 1024));
        }
        if (bytes >= 1024L) {
            return String.format(Locale.ROOT, "%.1fKB", bytes / 1024.0);
        }
        return bytes + "B";
    }
}
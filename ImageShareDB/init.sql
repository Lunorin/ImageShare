CREATE DATABASE IF NOT EXISTS image_share_annotate
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE image_share_annotate;

CREATE TABLE IF NOT EXISTS users (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  username VARCHAR(50) NOT NULL COMMENT '登录用户名，唯一',
  password VARCHAR(255) NOT NULL COMMENT '密码字段',
  display_name VARCHAR(100) NOT NULL COMMENT '显示名称',
  email VARCHAR(100) DEFAULT NULL COMMENT '邮箱，可为空',
  role ENUM('sharer','annotator','admin') NOT NULL DEFAULT 'sharer' COMMENT '用户角色',
  authorized TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否授权/激活；标注者需管理员授权',
  bio VARCHAR(500) DEFAULT NULL COMMENT '个人简介',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_username (username),
  UNIQUE KEY uk_users_email (email),
  KEY idx_users_role_authorized (role, authorized)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

CREATE TABLE IF NOT EXISTS images (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '图像ID',
  sharer_id BIGINT UNSIGNED NOT NULL COMMENT '分享者用户ID',
  file_path VARCHAR(500) NOT NULL COMMENT '图像存储路径',
  original_name VARCHAR(255) DEFAULT NULL COMMENT '原始文件名',
  mime_type VARCHAR(100) DEFAULT NULL COMMENT '文件MIME类型',
  file_size BIGINT UNSIGNED DEFAULT NULL COMMENT '文件大小，字节',
  description TEXT NOT NULL COMMENT '图像基本情况文字信息',
  annotation_mode ENUM('free','paid') NOT NULL DEFAULT 'free' COMMENT '标注模式：免费随机/付费指定',
  paid_annotator_id BIGINT UNSIGNED DEFAULT NULL COMMENT '付费指定的标注者用户ID',
  deadline DATETIME DEFAULT NULL COMMENT '付费标注截止时间',
  status ENUM('pending','assigned','annotated','expired') NOT NULL DEFAULT 'pending' COMMENT '图像标注状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_images_sharer (sharer_id),
  KEY idx_images_status_mode (status, annotation_mode),
  KEY idx_images_paid_annotator (paid_annotator_id),
  KEY idx_images_created_at (created_at),
  CONSTRAINT fk_images_sharer FOREIGN KEY (sharer_id) REFERENCES users (id)
    ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_images_paid_annotator FOREIGN KEY (paid_annotator_id) REFERENCES users (id)
    ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT chk_images_paid_fields CHECK (
    (annotation_mode = 'free' AND paid_annotator_id IS NULL AND deadline IS NULL)
    OR (annotation_mode = 'paid' AND paid_annotator_id IS NOT NULL AND deadline IS NOT NULL)
  )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='图像表';

CREATE TABLE IF NOT EXISTS annotations (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '标注ID',
  image_id BIGINT UNSIGNED NOT NULL COMMENT '图像ID',
  annotator_id BIGINT UNSIGNED NOT NULL COMMENT '标注者用户ID',
  content TEXT NOT NULL COMMENT '解释性标注文字信息',
  angle VARCHAR(50) DEFAULT NULL COMMENT '标注角度，如构图/色彩/情感/主题等',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '标注时间',
  PRIMARY KEY (id),
  KEY idx_annotations_image (image_id, created_at),
  KEY idx_annotations_annotator (annotator_id),
  CONSTRAINT fk_annotations_annotator FOREIGN KEY (annotator_id) REFERENCES users (id)
    ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_annotations_image FOREIGN KEY (image_id) REFERENCES images (id)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='图像解释性标注表';

CREATE TABLE IF NOT EXISTS backup_records (
  id VARCHAR(64) NOT NULL COMMENT '备份ID，如 bk_20250316020000',
  status VARCHAR(20) NOT NULL COMMENT '备份状态：success/failed/running',
  size VARCHAR(30) DEFAULT NULL COMMENT '备份大小，如 1.2GB',
  file_path VARCHAR(500) DEFAULT NULL COMMENT '备份文件存储路径',
  remark VARCHAR(255) DEFAULT NULL COMMENT '备注',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '备份时间',
  PRIMARY KEY (id),
  KEY idx_backup_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统数据备份记录表';

-- 演示账户：密码为课程演示用明文口令，生产环境请改为加盐哈希存储
INSERT IGNORE INTO users (username, password, display_name, email, role, authorized, bio) VALUES
('admin', '123456', '系统管理员', 'admin@example.com', 'admin', 1, NULL),
('sharer', '123456', '分享者', 'sharer@example.com', 'sharer', 1, NULL),
('annotator', '123456', '标注者', 'annotator@example.com', 'annotator', 1, NULL);

CREATE TABLE `category` (
  `id` int unsigned NOT NULL AUTO_INCREMENT,
  `name` varchar(64) NOT NULL,
  `sort_order` int NOT NULL DEFAULT '0' COMMENT '展示排序',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='课程分类表';

CREATE TABLE `document` (
  `id` int unsigned NOT NULL AUTO_INCREMENT,
  `title` varchar(128) NOT NULL,
  `original_name` varchar(255) NOT NULL DEFAULT '',
  `category_id` int unsigned NOT NULL,
  `uploader_id` int unsigned NOT NULL,
  `file_path` varchar(255) NOT NULL COMMENT '服务器上的存储路径',
  `file_size` bigint unsigned NOT NULL DEFAULT '0' COMMENT '字节数',
  `file_type` varchar(16) NOT NULL COMMENT 'pdf/zip/docx',
  `audit_status` tinyint NOT NULL DEFAULT '0' COMMENT '0=待审核 1=通过 2=驳回',
  `audit_reason` varchar(255) DEFAULT NULL,
  `download_count` int unsigned NOT NULL DEFAULT '0' COMMENT '冗余计数，与 download_record 同事务更新',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_category_status` (`category_id`,`audit_status`),
  KEY `idx_uploader_time` (`uploader_id`,`created_at`),
  KEY `idx_title` (`title`),
  KEY `idx_category_time` (`category_id`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=1036 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='资料表';

CREATE TABLE `download_record` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `document_id` int unsigned NOT NULL,
  `user_id` int unsigned NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_doc` (`document_id`),
  KEY `idx_user_time` (`user_id`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='下载记录表';

CREATE TABLE `user` (
  `id` int unsigned NOT NULL AUTO_INCREMENT,
  `username` varchar(32) NOT NULL COMMENT '登录账号',
  `password_hash` varchar(60) NOT NULL COMMENT 'BCrypt 加密结果，绝不存明文',
  `role` tinyint NOT NULL DEFAULT '1' COMMENT '1=学生 2=管理员',
  `phone` varchar(20) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';

-- 学序 StudyFlow，仅供本机专用测试库首次初始化。
-- 必须使用 mysql 批处理模式，禁止 --force。库名已存在时首条语句失败并停止。
-- MySQL DDL 会隐式提交，失败后先检查现场，禁止自动删库或覆盖重跑。
CREATE DATABASE `studyflow_test` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin;
USE `studyflow_test`;
SET NAMES utf8mb4;
SET SESSION time_zone = '+00:00';

-- 账号与资料/F-01、11
CREATE TABLE `app_user` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` VARCHAR(64) NOT NULL COMMENT '用户名，去首尾空格后唯一且只读',
  `nickname` VARCHAR(64) NOT NULL COMMENT '昵称，注册时取用户名',
  `email` VARCHAR(254) NOT NULL COMMENT '邮箱，格式校验，暂不唯一',
  `password_hash` VARCHAR(255) NOT NULL COMMENT '自适应口令编码结果，含算法参数',
  `avatar_key` VARCHAR(255) NULL DEFAULT NULL COMMENT '头像存储键，空用默认头像',
  `role` VARCHAR(16) NOT NULL DEFAULT 'LEARNER' COMMENT 'LEARNER或ADMIN',
  `enabled` TINYINT NOT NULL DEFAULT 1 COMMENT '启用标志',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后写入时间，更新时刷新',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本，每次更新加一',
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_username (`username`),
  KEY idx_role_enabled (`role`, `enabled`),
  CONSTRAINT ck_app_user_1 CHECK (`role` IN ('LEARNER','ADMIN')),
  CONSTRAINT ck_app_user_2 CHECK (enabled IN (0,1)),
  CONSTRAINT ck_app_user_3 CHECK (`version` >= 0)
) ENGINE=InnoDB COMMENT='账号与资料';

-- 登录会话/F-01
CREATE TABLE `auth_session` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` BIGINT NOT NULL COMMENT '账号',
  `refresh_digest` BINARY(32) NOT NULL COMMENT '刷新凭据摘要，轮换替换',
  `expires_at` DATETIME(3) NOT NULL COMMENT '绝对失效时刻',
  `revoked_at` DATETIME(3) NULL DEFAULT NULL COMMENT '退出或撤销时刻',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后写入时间，更新时刷新',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本，每次更新加一',
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_refresh_digest (`refresh_digest`),
  KEY idx_user_id_revoked_at (`user_id`, `revoked_at`),
  KEY idx_expires_at (`expires_at`),
  CONSTRAINT fk_auth_session_user_id FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT ck_auth_session_1 CHECK (`version` >= 0)
) ENGINE=InnoDB COMMENT='登录会话';

-- 学习小组/F-07、12
CREATE TABLE `study_group` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` VARCHAR(100) NOT NULL COMMENT '组名',
  `description` TEXT NULL COMMENT '小组说明',
  `leader_id` BIGINT NOT NULL COMMENT '当前组长',
  `invite_code` CHAR(6) NOT NULL COMMENT '大写字母与数字，长期有效',
  `enabled` TINYINT NOT NULL DEFAULT 1 COMMENT '停用后组内只读',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后写入时间，更新时刷新',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本，每次更新加一',
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_invite_code (`invite_code`),
  KEY idx_leader_id_enabled (`leader_id`, `enabled`),
  CONSTRAINT fk_study_group_leader_id FOREIGN KEY (`leader_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT ck_study_group_1 CHECK (invite_code REGEXP '^[A-Z0-9]{6}$'),
  CONSTRAINT ck_study_group_2 CHECK (enabled IN (0,1)),
  CONSTRAINT ck_study_group_3 CHECK (`version` >= 0)
) ENGINE=InnoDB COMMENT='学习小组';

-- 成员关系/F-07、08、12
CREATE TABLE `group_member` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `group_id` BIGINT NOT NULL COMMENT '所属组',
  `user_id` BIGINT NOT NULL COMMENT '成员',
  `joined_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '最近一次入组时间',
  `removed_at` DATETIME(3) NULL DEFAULT NULL COMMENT '空表示当前在组',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后写入时间，更新时刷新',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本，每次更新加一',
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_group_id_user_id (`group_id`, `user_id`),
  KEY idx_user_id_removed_at (`user_id`, `removed_at`, `group_id`),
  CONSTRAINT fk_group_member_group_id FOREIGN KEY (`group_id`) REFERENCES `study_group` (`id`),
  CONSTRAINT fk_group_member_user_id FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT ck_group_member_1 CHECK (`version` >= 0)
) ENGINE=InnoDB COMMENT='成员关系';

-- 全站任务类别/F-13
CREATE TABLE `task_category` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` VARCHAR(100) NOT NULL COMMENT '名称，去首尾空格且忽略大小写',
  `description` TEXT NULL COMMENT '说明',
  `enabled` TINYINT NOT NULL DEFAULT 1 COMMENT '是否允许新关联',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后写入时间，更新时刷新',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本，每次更新加一',
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_name ((LOWER(`name`))),
  CONSTRAINT ck_task_category_1 CHECK (enabled IN (0,1)),
  CONSTRAINT ck_task_category_2 CHECK (`version` >= 0)
) ENGINE=InnoDB COMMENT='全站任务类别';

-- 个人清单/F-05、06
CREATE TABLE `study_list` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` BIGINT NOT NULL COMMENT '所有者',
  `name` VARCHAR(100) NOT NULL COMMENT '清单名称',
  `color` CHAR(7) NOT NULL DEFAULT '#2372F7' COMMENT '十六进制颜色',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后写入时间，更新时刷新',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本，每次更新加一',
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_user_id_name (`user_id`, `name`),
  CONSTRAINT fk_study_list_user_id FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT ck_study_list_1 CHECK (color REGEXP '^#[0-9a-fA-F]{6}$'),
  CONSTRAINT ck_study_list_2 CHECK (`version` >= 0)
) ENGINE=InnoDB COMMENT='个人清单';

-- 个人标签/F-05、06
CREATE TABLE `study_tag` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` BIGINT NOT NULL COMMENT '所有者',
  `name` VARCHAR(100) NOT NULL COMMENT '规范化标签名',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后写入时间，更新时刷新',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本，每次更新加一',
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_user_id_name (`user_id`, `name`),
  CONSTRAINT fk_study_tag_user_id FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT ck_study_tag_1 CHECK (`version` >= 0)
) ENGINE=InnoDB COMMENT='个人标签';

-- 统一任务/F-02、04、06、08、10、15
CREATE TABLE `study_task` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `creator_id` BIGINT NOT NULL COMMENT '创建者或分配人',
  `assignee_id` BIGINT NOT NULL COMMENT '唯一负责人，个人任务即所有者',
  `group_id` BIGINT NULL DEFAULT NULL COMMENT '空为个人任务',
  `category_id` BIGINT NULL DEFAULT NULL COMMENT '系统类别',
  `list_id` BIGINT NULL DEFAULT NULL COMMENT '个人任务空值表示收集箱',
  `title` VARCHAR(255) NOT NULL COMMENT '任务名称',
  `description` TEXT NULL COMMENT '学习内容',
  `due_date` DATE NULL DEFAULT NULL COMMENT '业务截止日',
  `due_time` TIME NULL DEFAULT NULL COMMENT '截止时分，须有日期',
  `progress` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '当前整数百分比',
  `progress_note` TEXT NULL COMMENT '无历史时当前进度说明',
  `reopen_progress` TINYINT UNSIGNED NULL DEFAULT NULL COMMENT '手动完成前的进度快照',
  `completed_at` DATETIME(3) NULL DEFAULT NULL COMMENT '当前这次完成时刻',
  `deleted_at` DATETIME(3) NULL DEFAULT NULL COMMENT '个人任务进入垃圾桶时刻',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后写入时间，更新时刷新',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本，每次更新加一',
  PRIMARY KEY (`id`),
  KEY idx_assignee_id_deleted_at (`assignee_id`, `deleted_at`, `due_date`),
  KEY idx_group_id_progress (`group_id`, `progress`),
  KEY idx_category_id_deleted_at (`category_id`, `deleted_at`),
  KEY idx_list_id_deleted_at (`list_id`, `deleted_at`),
  KEY idx_assignee_id_group_id (`assignee_id`, `group_id`, `deleted_at`, `completed_at`),
  KEY idx_creator_id (`creator_id`),
  CONSTRAINT fk_study_task_creator_id FOREIGN KEY (`creator_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT fk_study_task_assignee_id FOREIGN KEY (`assignee_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT fk_study_task_group_id FOREIGN KEY (`group_id`) REFERENCES `study_group` (`id`),
  CONSTRAINT fk_study_task_category_id FOREIGN KEY (`category_id`) REFERENCES `task_category` (`id`),
  CONSTRAINT fk_study_task_list_id FOREIGN KEY (`list_id`) REFERENCES `study_list` (`id`),
  CONSTRAINT ck_study_task_1 CHECK (progress <= 100),
  CONSTRAINT ck_study_task_2 CHECK (reopen_progress <= 99),
  CONSTRAINT ck_study_task_3 CHECK ((progress = 100) = (completed_at IS NOT NULL)),
  CONSTRAINT ck_study_task_4 CHECK (due_time IS NULL OR (due_date IS NOT NULL AND due_time BETWEEN '00:00:00' AND '23:59:00' AND SECOND(due_time) = 0)),
  CONSTRAINT ck_study_task_5 CHECK ((group_id IS NULL AND creator_id = assignee_id) OR (group_id IS NOT NULL AND list_id IS NULL AND deleted_at IS NULL)),
  CONSTRAINT ck_study_task_6 CHECK (`version` >= 0)
) ENGINE=InnoDB COMMENT='统一任务';

-- 学习子项/F-03、04
CREATE TABLE `task_step` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_id` BIGINT NOT NULL COMMENT '主任务',
  `title` VARCHAR(255) NOT NULL COMMENT '子项名称',
  `position` INT NOT NULL DEFAULT 0 COMMENT '显示顺序',
  `done` TINYINT NOT NULL DEFAULT 0 COMMENT '是否勾选',
  `reopen_pending` TINYINT NOT NULL DEFAULT 0 COMMENT '一键完成前是否未勾选',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后写入时间，更新时刷新',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本，每次更新加一',
  PRIMARY KEY (`id`),
  KEY idx_task_id_position (`task_id`, `position`, `id`),
  CONSTRAINT fk_task_step_task_id FOREIGN KEY (`task_id`) REFERENCES `study_task` (`id`) ON DELETE CASCADE,
  CONSTRAINT ck_task_step_1 CHECK (`position` >= 0),
  CONSTRAINT ck_task_step_2 CHECK (done IN (0,1)),
  CONSTRAINT ck_task_step_3 CHECK (reopen_pending IN (0,1)),
  CONSTRAINT ck_task_step_4 CHECK (`version` >= 0)
) ENGINE=InnoDB COMMENT='学习子项';

-- 任务标签关联/F-05
CREATE TABLE `task_tag` (
  `task_id` BIGINT NOT NULL COMMENT '个人任务',
  `tag_id` BIGINT NOT NULL COMMENT '同属一人的标签',
  PRIMARY KEY (`task_id`, `tag_id`),
  KEY idx_tag_id_task_id (`tag_id`, `task_id`),
  CONSTRAINT fk_task_tag_task_id FOREIGN KEY (`task_id`) REFERENCES `study_task` (`id`) ON DELETE CASCADE,
  CONSTRAINT fk_task_tag_tag_id FOREIGN KEY (`tag_id`) REFERENCES `study_tag` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='任务标签关联';

-- 进度变更/F-04、08
CREATE TABLE `progress_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_id` BIGINT NOT NULL COMMENT '变更任务',
  `actor_id` BIGINT NOT NULL COMMENT '操作者',
  `task_version` INT NOT NULL COMMENT '产生变更的任务版本',
  `from_progress` TINYINT UNSIGNED NOT NULL COMMENT '原百分比',
  `to_progress` TINYINT UNSIGNED NOT NULL COMMENT '新百分比',
  `note` TEXT NULL COMMENT '可修改的进度备注',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后写入时间，更新时刷新',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本，每次更新加一',
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_task_id_task_version (`task_id`, `task_version`),
  KEY idx_task_id_created_at (`task_id`, `created_at`, `id`),
  CONSTRAINT fk_progress_record_task_id FOREIGN KEY (`task_id`) REFERENCES `study_task` (`id`) ON DELETE CASCADE,
  KEY idx_actor_id (`actor_id`),
  CONSTRAINT fk_progress_record_actor_id FOREIGN KEY (`actor_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT ck_progress_record_1 CHECK (task_version >= 0),
  CONSTRAINT ck_progress_record_2 CHECK (from_progress <= 100 AND to_progress <= 100 AND from_progress <> to_progress),
  CONSTRAINT ck_progress_record_3 CHECK (`version` >= 0)
) ENGINE=InnoDB COMMENT='进度变更';

-- 评论/F-09
CREATE TABLE `task_comment` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_id` BIGINT NOT NULL COMMENT '关联任务',
  `author_id` BIGINT NOT NULL COMMENT '评论作者',
  `body` TEXT NOT NULL COMMENT '评论纯文本',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后写入时间，更新时刷新',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本，每次更新加一',
  PRIMARY KEY (`id`),
  KEY idx_task_id_created_at (`task_id`, `created_at`, `id`),
  CONSTRAINT fk_task_comment_task_id FOREIGN KEY (`task_id`) REFERENCES `study_task` (`id`) ON DELETE CASCADE,
  KEY idx_author_id (`author_id`),
  CONSTRAINT fk_task_comment_author_id FOREIGN KEY (`author_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT ck_task_comment_1 CHECK (`version` >= 0)
) ENGINE=InnoDB COMMENT='评论';

-- 公告/F-14
CREATE TABLE `announcement` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `publisher_id` BIGINT NOT NULL COMMENT '原发布人',
  `title` VARCHAR(255) NOT NULL COMMENT '公告标题',
  `body` TEXT NOT NULL COMMENT '正文纯文本',
  `status` VARCHAR(16) NOT NULL DEFAULT 'PUBLISHED' COMMENT 'PUBLISHED或WITHDRAWN',
  `published_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '首次发布时间，编辑保留',
  `edited_at` DATETIME(3) NULL DEFAULT NULL COMMENT '最近编辑时间，对应前端updatedAt',
  `withdrawn_at` DATETIME(3) NULL DEFAULT NULL COMMENT '下线时间',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后写入时间，更新时刷新',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本，每次更新加一',
  PRIMARY KEY (`id`),
  KEY idx_status_published_at (`status`, `published_at`, `id`),
  KEY idx_publisher_id (`publisher_id`),
  CONSTRAINT fk_announcement_publisher_id FOREIGN KEY (`publisher_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT ck_announcement_1 CHECK (`status` IN ('PUBLISHED','WITHDRAWN')),
  CONSTRAINT ck_announcement_2 CHECK ((`status` = 'WITHDRAWN') = (withdrawn_at IS NOT NULL)),
  CONSTRAINT ck_announcement_3 CHECK (`version` >= 0)
) ENGINE=InnoDB COMMENT='公告';

-- 首次阅读/F-14
CREATE TABLE `announcement_read` (
  `user_id` BIGINT NOT NULL COMMENT '读者',
  `announcement_id` BIGINT NOT NULL COMMENT '已查看的公告',
  `read_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '首次主动查看时间',
  PRIMARY KEY (`user_id`, `announcement_id`),
  KEY idx_announcement_id_user_id (`announcement_id`, `user_id`),
  CONSTRAINT fk_announcement_read_user_id FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT fk_announcement_read_announcement_id FOREIGN KEY (`announcement_id`) REFERENCES `announcement` (`id`)
) ENGINE=InnoDB COMMENT='首次阅读';

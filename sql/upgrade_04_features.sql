-- =====================================================================
-- 功能升级：JWT 鉴权 / 教师账号 / 审核留痕 / 实习总结评分 / 操作日志
-- 在 Navicat 或 mysql 客户端中执行本脚本（只需执行一次）
-- 建议先备份：mysqldump -uroot -p internship_db > backup.sql
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. 教师表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `teacher` (
  `id`            bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username`      varchar(50)  NOT NULL COMMENT '登录账号',
  `name`          varchar(50)  NOT NULL COMMENT '姓名',
  `password`      varchar(100) NOT NULL COMMENT 'BCrypt 加密密码',
  `phone`         varchar(20)  DEFAULT NULL COMMENT '联系电话',
  `role_level`    tinyint      NOT NULL DEFAULT 1 COMMENT '0超级管理员 1普通教师',
  `class_scope`   varchar(255) DEFAULT NULL COMMENT '负责的班级，多个用逗号分隔；为空表示不限',
  `status`        tinyint      NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
  `create_time`   datetime     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_teacher_username` (`username`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '教师账号表';

-- 预置超级管理员 admin / 123456（BCrypt 加密后的密码）
-- 该 hash 已用 BCryptPasswordEncoder 实测：matches("123456", hash) = true
INSERT INTO `teacher` (`username`, `name`, `password`, `role_level`, `class_scope`, `status`)
SELECT 'admin', '超级管理员', '$2a$10$L6PBQqEKvKDB613Q7IrneeXfGqr3QJtnsI8tD571roAgyhu68TKna', 0, NULL, 1
WHERE NOT EXISTS (SELECT 1 FROM `teacher` WHERE `username` = 'admin');

-- ---------------------------------------------------------------------
-- 2. 实习记录：审核留痕
-- ---------------------------------------------------------------------
ALTER TABLE `internship_record`
  ADD COLUMN `auditor`     varchar(50) DEFAULT NULL COMMENT '审核人' AFTER `reject_reason`,
  ADD COLUMN `audit_time`  datetime    DEFAULT NULL COMMENT '审核时间' AFTER `auditor`;

-- ---------------------------------------------------------------------
-- 3. 实习记录：实习总结与成绩
-- ---------------------------------------------------------------------
ALTER TABLE `internship_record`
  ADD COLUMN `summary`       text         DEFAULT NULL COMMENT '学生实习总结' AFTER `audit_time`,
  ADD COLUMN `attachment`    varchar(255) DEFAULT NULL COMMENT '实习证明附件路径' AFTER `summary`,
  ADD COLUMN `summary_time`  datetime     DEFAULT NULL COMMENT '总结提交时间' AFTER `attachment`,
  ADD COLUMN `score`         decimal(5,1) DEFAULT NULL COMMENT '成绩' AFTER `summary_time`,
  ADD COLUMN `score_level`   varchar(10)  DEFAULT NULL COMMENT '等级：优/良/中/及格/不及格' AFTER `score`,
  ADD COLUMN `score_comment` varchar(500) DEFAULT NULL COMMENT '评分评语' AFTER `score_level`,
  ADD COLUMN `score_time`    datetime     DEFAULT NULL COMMENT '评分时间' AFTER `score_comment`,
  ADD COLUMN `scorer`        varchar(50)  DEFAULT NULL COMMENT '评分教师' AFTER `score_time`;

-- ---------------------------------------------------------------------
-- 4. 就业记录：审核留痕
-- ---------------------------------------------------------------------
ALTER TABLE `employment_record`
  ADD COLUMN `reject_reason` varchar(255) DEFAULT NULL COMMENT '驳回原因' AFTER `status`,
  ADD COLUMN `auditor`       varchar(50)  DEFAULT NULL COMMENT '审核人' AFTER `reject_reason`,
  ADD COLUMN `audit_time`    datetime     DEFAULT NULL COMMENT '审核时间' AFTER `auditor`;

-- ---------------------------------------------------------------------
-- 5. 操作日志表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `operation_log` (
  `id`           bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `operator`     varchar(50)  DEFAULT NULL COMMENT '操作人账号',
  `operator_name` varchar(50) DEFAULT NULL COMMENT '操作人姓名',
  `role`         varchar(20)  DEFAULT NULL COMMENT '角色：admin/teacher/student',
  `module`       varchar(50)  DEFAULT NULL COMMENT '模块',
  `action`       varchar(50)  DEFAULT NULL COMMENT '动作',
  `detail`       varchar(500) DEFAULT NULL COMMENT '详情',
  `ip`           varchar(50)  DEFAULT NULL COMMENT 'IP',
  `create_time`  datetime     DEFAULT CURRENT_TIMESTAMP COMMENT '时间',
  PRIMARY KEY (`id`),
  KEY `idx_log_time` (`create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '操作日志表';

-- ---------------------------------------------------------------------
-- 6. 企业表补充城市字段（就业去向地图用）
-- ---------------------------------------------------------------------
ALTER TABLE `company`
  ADD COLUMN `city` varchar(50) DEFAULT NULL COMMENT '城市' AFTER `phone`;

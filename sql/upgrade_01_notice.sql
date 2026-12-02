-- 功能一：公告管理升级（重要通知 + 逻辑删除 + 修改时间）
-- 在 Navicat / MySQL 中执行本脚本（只需执行一次）

ALTER TABLE `notice`
  ADD COLUMN `important` tinyint NOT NULL DEFAULT 0 COMMENT '0普通 1重要',
  ADD COLUMN `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  ADD COLUMN `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '0未删除 1已删除';

UPDATE `notice` SET `update_time` = `create_time` WHERE `update_time` IS NULL;

-- =====================================================================
-- 附件上传：实习 / 就业记录支持上传证明材料
-- 说明：文件本身存在磁盘（默认 D:/uploads），数据库只存相对路径
-- 执行前请确认列是否已存在，避免重复执行报 Duplicate column
-- =====================================================================

-- 当前已知状态：
--   internship_record.attachment       已存在（用于实习证明附件）
--   internship_record.attachment_name  待新增
--   employment_record.attachment       待新增
--   employment_record.attachment_name  待新增

-- 1. 实习记录：附件原始文件名
ALTER TABLE `internship_record`
  ADD COLUMN `attachment_name` varchar(255) DEFAULT NULL COMMENT '附件原始文件名' AFTER `attachment`;

-- 2. 就业记录：就业协议/三方协议附件
ALTER TABLE `employment_record`
  ADD COLUMN `attachment` varchar(255) DEFAULT NULL COMMENT '就业协议书附件路径' AFTER `city`;

-- 3. 就业记录：附件原始文件名
ALTER TABLE `employment_record`
  ADD COLUMN `attachment_name` varchar(255) DEFAULT NULL COMMENT '附件原始文件名' AFTER `attachment`;

-- 4. 查看结果
SELECT '实习' AS 表, id, company_name, attachment, attachment_name FROM internship_record
UNION ALL
SELECT '就业' AS 表, id, company_name, attachment, attachment_name FROM employment_record;

-- 班级名称统一 / 手机号校验 —— 数据库层辅助脚本（可选执行）
-- 说明：真正的规范化逻辑在 Java 代码（ClassNameUtils / PhoneUtils）里，
--       本脚本用于历史数据清洗和对后续写入的兜底提示。

-- 1) 查看当前有多少种班级写法
SELECT class_name, COUNT(*) AS cnt
FROM student
GROUP BY class_name
ORDER BY cnt DESC;

-- 2) 预览：哪些班级写法不规范（含中文数字、空格、括号、第字）
SELECT id, student_no, name, class_name
FROM student
WHERE class_name REGEXP '[一二三四五六七八九十（）()[:space:]第]';

-- 3) 常见替换（按你的实际数据调整；执行前建议先备份）
-- UPDATE student SET class_name = REPLACE(class_name, '一班', '1班') WHERE class_name LIKE '%一班%';
-- UPDATE student SET class_name = REPLACE(class_name, '二班', '2班') WHERE class_name LIKE '%二班%';
-- UPDATE student SET class_name = REPLACE(class_name, '三班', '3班') WHERE class_name LIKE '%三班%';
-- UPDATE student SET class_name = TRIM(REPLACE(REPLACE(class_name, '第', ''), ' ', ''))
-- WHERE class_name LIKE '%第%' OR class_name LIKE '% %';

-- 4) 查看手机号不合法/含分隔符的记录
SELECT id, student_no, name, phone
FROM student
WHERE phone IS NOT NULL AND phone <> ''
  AND (phone REGEXP '[^0-9]' OR (phone NOT REGEXP '^1[3-9][0-9]{9}$' AND phone NOT REGEXP '^0[0-9]{9,11}$'));

-- 5) 推荐：给手机号加格式约束（MySQL 8.0.16+ 支持 CHECK，需表无非法存量数据才能加成功）
-- ALTER TABLE student
--   ADD CONSTRAINT chk_student_phone
--   CHECK (phone IS NULL OR phone = '' OR phone REGEXP '^(1[3-9][0-9]{9}|0[0-9]{9,11})$');

-- 6) 推荐：待审核手机号同样约束
-- ALTER TABLE student
--   ADD CONSTRAINT chk_student_pending_phone
--   CHECK (pending_phone IS NULL OR pending_phone REGEXP '^1[3-9][0-9]{9}$');

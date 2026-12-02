-- 功能二：统计看板（只读查询，无需建表）
-- 说明：看板后端直接使用 internship_record / employment_record / student 三张表，
--      本文件只是给你在 Navicat 里核对统计口径用的参考 SQL。

-- 1. 实习审核状态分布
SELECT status, COUNT(*) AS cnt FROM internship_record GROUP BY status;

-- 2. 就业审核状态分布（已通过视为已落实就业）
SELECT status, COUNT(*) AS cnt FROM employment_record GROUP BY status;

-- 3. 按班级统计：学生数 / 实习通过 / 就业通过
SELECT s.class_name,
       COUNT(DISTINCT s.student_no) AS student_cnt,
       COUNT(DISTINCT CASE WHEN i.status = 1 THEN i.student_no END) AS intern_pass_cnt,
       COUNT(DISTINCT CASE WHEN e.status = 1 THEN e.student_no END) AS employ_pass_cnt
FROM student s
LEFT JOIN internship_record i ON s.student_no = i.student_no
LEFT JOIN employment_record e ON s.student_no = e.student_no
GROUP BY s.class_name;

-- 4. 近 12 个月提交趋势
SELECT DATE_FORMAT(create_time, '%Y-%m') AS ym, COUNT(*) AS cnt
FROM internship_record
WHERE create_time >= DATE_SUB(CURDATE(), INTERVAL 12 MONTH)
GROUP BY ym ORDER BY ym;

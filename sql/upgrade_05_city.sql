-- =====================================================================
-- 城市去向数据补全：学生自己填写的企业也要能在地图上显示
-- 说明：学生输入企业库中不存在的企业时，企业库没有对应城市，
--       因此把「工作城市」直接存在实习/就业记录上，不依赖企业库。
-- =====================================================================

-- 1. 实习记录：工作城市
ALTER TABLE `internship_record`
  ADD COLUMN `city` varchar(50) DEFAULT NULL COMMENT '工作城市（学生填写）' AFTER `position`;

-- 2. 就业记录：工作城市
ALTER TABLE `employment_record`
  ADD COLUMN `city` varchar(50) DEFAULT NULL COMMENT '工作城市（学生填写）' AFTER `position`;

-- 3. 给历史数据补城市（按企业名关键字推断，仅作一次性兜底）
UPDATE `internship_record`
SET `city` = CASE
    WHEN `company_name` LIKE '%北京%' THEN '北京'
    WHEN `company_name` LIKE '%上海%' THEN '上海'
    WHEN `company_name` LIKE '%广州%' THEN '广州'
    WHEN `company_name` LIKE '%深圳%' THEN '深圳'
    WHEN `company_name` LIKE '%杭州%' THEN '杭州'
    WHEN `company_name` LIKE '%南京%' THEN '南京'
    WHEN `company_name` LIKE '%武汉%' THEN '武汉'
    WHEN `company_name` LIKE '%成都%' THEN '成都'
    WHEN `company_name` LIKE '%西安%' THEN '西安'
    WHEN `company_name` LIKE '%字节跳动%' THEN '北京'
    WHEN `company_name` LIKE '%阿里%' THEN '杭州'
    WHEN `company_name` LIKE '%腾讯%' THEN '深圳'
    WHEN `company_name` LIKE '%百度%' THEN '北京'
    WHEN `company_name` LIKE '%美团%' THEN '北京'
    WHEN `company_name` LIKE '%京东%' THEN '北京'
    WHEN `company_name` LIKE '%华为%' THEN '深圳'
    ELSE NULL
END
WHERE `city` IS NULL;

UPDATE `employment_record`
SET `city` = CASE
    WHEN `company_name` LIKE '%北京%' THEN '北京'
    WHEN `company_name` LIKE '%上海%' THEN '上海'
    WHEN `company_name` LIKE '%广州%' THEN '广州'
    WHEN `company_name` LIKE '%深圳%' THEN '深圳'
    WHEN `company_name` LIKE '%杭州%' THEN '杭州'
    WHEN `company_name` LIKE '%南京%' THEN '南京'
    WHEN `company_name` LIKE '%武汉%' THEN '武汉'
    WHEN `company_name` LIKE '%成都%' THEN '成都'
    WHEN `company_name` LIKE '%西安%' THEN '西安'
    WHEN `company_name` LIKE '%字节跳动%' THEN '北京'
    WHEN `company_name` LIKE '%阿里%' THEN '杭州'
    WHEN `company_name` LIKE '%腾讯%' THEN '深圳'
    WHEN `company_name` LIKE '%百度%' THEN '北京'
    WHEN `company_name` LIKE '%美团%' THEN '北京'
    WHEN `company_name` LIKE '%京东%' THEN '北京'
    WHEN `company_name` LIKE '%华为%' THEN '深圳'
    ELSE NULL
END
WHERE `city` IS NULL;

-- 4. 结果检查
SELECT '实习记录' AS 表, id, company_name, city FROM internship_record
UNION ALL
SELECT '就业记录' AS 表, id, company_name, city FROM employment_record;

package com.example.internship_system.common;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 城市工具：把各种写法的城市名规范化成统一标准名，便于地图统计。
 * <p>
 * 例如：武汉 / 武汉市 / 湖北省武汉市 / 湖北武汉 / wuhan → 武汉
 * <p>
 * 学生自己填写的企业也能记录城市，因此城市值可能不规范，
 * 统一在这里做一次归一化，避免「武汉市」和「武汉」被统计成两个点。
 */
public final class CityUtils {

    private CityUtils() {
    }

    /** 城市别名 → 标准名（标准名用于 ECharts 中国地图省份映射） */
    private static final Map<String, String> ALIAS = new LinkedHashMap<>();

    static {
        // 直辖市
        alias("北京", "北京", "北京市", "beijing", "bj");
        alias("上海", "上海", "上海市", "shanghai", "sh");
        alias("天津", "天津", "天津市", "tianjin", "tj");
        alias("重庆", "重庆", "重庆市", "chongqing", "cq");

        // 广东
        alias("广州", "广州市", "guangzhou", "gz", "羊城");
        alias("深圳", "深圳市", "shenzhen", "sz", "鹏城");
        alias("珠海", "珠海市", "zhuhai");
        alias("东莞", "东莞市", "dongguan");
        alias("佛山", "佛山市", "foshan");
        alias("中山", "中山市", "zhongshan");
        alias("惠州", "惠州市", "huizhou");
        alias("汕头", "汕头市", "shantou");

        // 浙江
        alias("杭州", "杭州市", "hangzhou", "hz");
        alias("宁波", "宁波市", "ningbo");
        alias("温州", "温州市", "wenzhou");
        alias("嘉兴", "嘉兴市", "jiaxing");
        alias("绍兴", "绍兴市", "shaoxing");
        alias("金华", "金华市", "jinhua");
        alias("义乌", "义乌市", "yiwu");

        // 江苏
        alias("南京", "南京市", "nanjing", "nj");
        alias("苏州", "苏州市", "suzhou");
        alias("无锡", "无锡市", "wuxi");
        alias("常州", "常州市", "changzhou");
        alias("南通", "南通市", "nantong");
        alias("扬州", "扬州市", "yangzhou");
        alias("徐州", "徐州市", "xuzhou");
        alias("昆山", "昆山市", "kunshan");

        // 湖北（学校所在省份，重点覆盖）
        alias("武汉", "武汉市", "wuhan", "wh", "江城");
        alias("宜昌", "宜昌市", "yichang");
        alias("襄阳", "襄阳市", "xiangyang");
        alias("黄石", "黄石市", "huangshi");
        alias("十堰", "十堰市", "shiyan");
        alias("荆州", "荆州市", "jingzhou");
        alias("孝感", "孝感市", "xiaogan");
        alias("黄冈", "黄冈市", "黄冈", "huanggang");
        alias("恩施", "恩施市", "enshi");

        // 四川
        alias("成都", "成都市", "chengdu", "cd");
        alias("绵阳", "绵阳市", "mianyang");

        // 其他重点城市
        alias("西安", "西安市", "xian", "xa", "西安市区");
        alias("长沙", "长沙市", "changsha");
        alias("郑州", "郑州市", "zhengzhou");
        alias("合肥", "合肥市", "hefei");
        alias("济南", "济南市", "jinan");
        alias("青岛", "青岛市", "qingdao");
        alias("烟台", "烟台市", "yantai");
        alias("潍坊", "潍坊市", "weifang");
        alias("福州", "福州市", "fuzhou");
        alias("厦门", "厦门市", "xiamen", "xm");
        alias("泉州", "泉州市", "quanzhou");
        alias("南昌", "南昌市", "nanchang");
        alias("石家庄", "石家庄市", "shijiazhuang");
        alias("保定", "保定市", "baoding");
        alias("唐山", "唐山市", "tangshan");
        alias("太原", "太原市", "taiyuan");
        alias("沈阳", "沈阳市", "shenyang");
        alias("大连", "大连市", "dalian");
        alias("长春", "长春市", "changchun");
        alias("哈尔滨", "哈尔滨市", "haerbin", "harbin");
        alias("南宁", "南宁市", "nanning");
        alias("昆明", "昆明市", "kunming");
        alias("贵阳", "贵阳市", "guiyang");
        alias("兰州", "兰州市", "lanzhou");
        alias("乌鲁木齐", "乌鲁木齐市", "wulumuqi");
        alias("呼和浩特", "呼和浩特市", "huhehaote");
        alias("银川", "银川市", "yinchuan");
        alias("西宁", "西宁市", "xining");
        alias("拉萨", "拉萨市", "lasa");
        alias("海口", "海口市", "haikou");
        alias("三亚", "三亚市", "sanya");

        // 特别行政区
        alias("香港", "香港特别行政区", "hongkong", "hk");
        alias("澳门", "澳门特别行政区", "macau", "macao");

        // 湖北省直辖县级市（省直辖县级行政区划下）
        alias("仙桃", "仙桃市", "xiantao");
        alias("潜江", "潜江市", "qianjiang");
        alias("天门", "天门市", "tianmen");
        alias("神农架", "神农架林区", "shennongjia");

        // 其他常见县级市 / 经济发达地区
        alias("雄安", "雄安新区", "雄安", "xiongan");
        alias("慈溪", "慈溪市", "cixi");
        alias("余姚", "余姚市", "yuyao");
        alias("乐清", "乐清市", "yueqing");
        alias("江阴", "江阴市", "jiangyin");
        alias("常熟", "常熟市", "changshu");
        alias("张家港", "张家港市", "zhangjiagang");
        alias("太仓", "太仓市", "taicang");
    }

    /**
     * 注册城市别名。标准名本身也会被注册，避免只写了标准名却匹配不到。
     */
    private static void alias(String standard, String... aliases) {
        ALIAS.put(standard.toLowerCase(), standard);
        for (String a : aliases) {
            if (a != null && !a.isEmpty()) {
                ALIAS.put(a.toLowerCase(), standard);
            }
        }
    }

    /**
     * 处理级联选择器传来的值。
     * 前端可能传完整路径 "湖北省 / 武汉市 / 武昌区"，也可能只传最后一级 "武汉市"。
     * 这里取出城市部分并规范化。
     */
    public static String fromCascader(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        // 按分隔符拆分，取所有段
        String[] parts = raw.split("[/,，\\s]+");
        // 从后往前找第一个能识别为城市的段
        for (int i = parts.length - 1; i >= 0; i--) {
            String seg = parts[i].trim();
            if (seg.isEmpty()) continue;
            String normalized = normalize(seg);
            if (normalized != null && isKnown(seg)) {
                return normalized;
            }
        }
        // 识别不到就取最后一段规范化
        return normalize(parts[parts.length - 1]);
    }

    /**
     * 规范化城市名：输入 null/空白返回 null
     */
    public static String normalize(String raw) {
        if (raw == null) {
            return null;
        }
        String s = raw.trim();
        if (s.isEmpty()) {
            return null;
        }
        // 去掉省/市/自治区等后缀和常见分隔符
        String key = s.replaceAll("[\\s·\\-_/]", "")
                .replace("特别行政区", "")
                .replace("自治区", "")
                .replace("省", "")
                .replace("市", "")
                .toLowerCase();

        // 精确匹配
        if (ALIAS.containsKey(key)) {
            return ALIAS.get(key);
        }
        // 包含匹配：如「湖北省武汉」「武汉光谷」
        for (Map.Entry<String, String> e : ALIAS.entrySet()) {
            String aliasKey = e.getKey();
            if (aliasKey.length() >= 2 && key.contains(aliasKey)) {
                return e.getValue();
            }
        }
        // 无法识别时原样返回（去掉首尾空白）
        return s;
    }

    /**
     * 城市是否可识别（能被映射到标准城市名）
     */
    public static boolean isKnown(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return false;
        }
        String key = raw.trim().replaceAll("[\\s·\\-_/]", "")
                .replace("特别行政区", "").replace("自治区", "").replace("省", "").replace("市", "").toLowerCase();
        return ALIAS.containsKey(key);
    }
}

package com.example.internship_system.common;

import java.util.Map;

import static java.util.Map.entry;

/**
 * 班级名称规范化工具。
 * <p>
 * 数据库里同一个班级可能被录成不同写法，例如：
 * 计科一班 / 计科1班 / 计科 1 班 / 计科（一）班 / 计科第1班 ……
 * 统计看板按班级分组、导出报表时就会出现“一班”和“1班”被当成两个班级的问题。
 * <p>
 * 处理规则：
 * 1. 全角字符转半角，去掉所有空白；
 * 2. 去掉“第”“()”“·”“-”等干扰符号；
 * 3. 中文数字（一~九十九）统一转成阿拉伯数字；
 * 4. 班级号后补“班”字（如“计科一一”→“计科11班”）；
 * 5. 没有班级号时补“1班”。
 */
public final class ClassNameUtils {

    private ClassNameUtils() {
    }

    private static final Map<Character, Integer> CN_DIGITS = Map.ofEntries(
            entry('零', 0), entry('〇', 0), entry('一', 1), entry('二', 2), entry('两', 2),
            entry('三', 3), entry('四', 4), entry('五', 5), entry('六', 6),
            entry('七', 7), entry('八', 8), entry('九', 9)
    );

    /**
     * 规范化班级名称，输入为 null 或空白时返回 null。
     */
    public static String normalize(String raw) {
        if (raw == null) {
            return null;
        }
        String s = raw.trim();
        if (s.isEmpty()) {
            return null;
        }

        // 1. 全角转半角 + 去空白
        StringBuilder sb = new StringBuilder(s.length());
        for (char c : s.toCharArray()) {
            if (c >= '０' && c <= '９') {
                sb.append((char) (c - '０' + '0'));
            } else if (c == '　' || Character.isWhitespace(c)) {
                continue;
            } else if (c == '（' || c == '）' || c == '【' || c == '】' || c == '〔' || c == '〕') {
                continue;
            } else {
                sb.append(c);
            }
        }
        s = sb.toString();

        // 2. 去掉干扰符号
        s = s.replace("第", "").replaceAll("[()\\[\\]·\\-_,、.]", "");
        if (s.isEmpty()) {
            return null;
        }

        // 3. 中文数字转阿拉伯数字
        s = convertChineseNumbers(s);

        // 4. 补“班”
        if (s.matches(".*\\d+班.*")) {
            // 已经含“数字+班”（允许后面还有“(专科)”这类后缀，括号已在前面被去掉）
            if (s.matches(".*\\d+班$")) {
                return s;
            }
            // 形如“计科1班专科”：数字+班 之后还有内容，保留原样即可
            return s.replace("班", "班").trim();
        }
        if (s.matches(".*\\d+$")) {
            return s + "班";
        }
        if (s.endsWith("班级")) {
            return s.substring(0, s.length() - 2) + "1班";
        }
        return s + "1班";
    }

    private static String convertChineseNumbers(String s) {
        StringBuilder out = new StringBuilder(s.length());
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (!CN_DIGITS.containsKey(c) && c != '十') {
                out.append(c);
                i++;
                continue;
            }
            int j = i;
            StringBuilder seg = new StringBuilder();
            while (j < s.length() && (CN_DIGITS.containsKey(s.charAt(j)) || s.charAt(j) == '十')) {
                seg.append(s.charAt(j));
                j++;
            }
            Integer value = chineseToInt(seg.toString());
            out.append(value != null ? value : seg);
            i = j;
        }
        return out.toString();
    }

    /**
     * “一”→“1”，“十”→“10”，“十二”→“12”，“二十一”→“21”
     */
    public static Integer chineseToInt(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        int pos = text.indexOf('十');
        if (pos < 0) {
            if (text.length() == 1) {
                return CN_DIGITS.get(text.charAt(0));
            }
            int value = 0;
            for (char c : text.toCharArray()) {
                Integer d = CN_DIGITS.get(c);
                if (d == null) {
                    return null;
                }
                value = value * 10 + d;
            }
            return value;
        }
        String before = text.substring(0, pos);
        String after = text.substring(pos + 1);
        int tens;
        if (before.isEmpty()) {
            tens = 1;
        } else if (before.length() == 1 && CN_DIGITS.containsKey(before.charAt(0))) {
            tens = CN_DIGITS.get(before.charAt(0));
        } else {
            return null;
        }
        int ones;
        if (after.isEmpty()) {
            ones = 0;
        } else if (after.length() == 1 && CN_DIGITS.containsKey(after.charAt(0))) {
            ones = CN_DIGITS.get(after.charAt(0));
        } else {
            return null;
        }
        return tens * 10 + ones;
    }
}

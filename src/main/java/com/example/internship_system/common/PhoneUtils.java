package com.example.internship_system.common;

import java.util.regex.Pattern;

/**
 * 手机号校验与规范化工具。
 * <p>
 * 支持两种输入：
 * - 中国大陆手机号：11 位，1 开头，第二位 3-9（如 13800138000）
 * - 固定电话：区号 + 号码，允许 - 分隔（如 027-12345678），总数字位数 7~15
 * <p>
 * 存储时统一去掉所有空格、-、（）等分隔符，只保留数字（固定电话保留开头的 0）。
 */
public final class PhoneUtils {

    private PhoneUtils() {
    }

    private static final Pattern MOBILE = Pattern.compile("^1[3-9]\\d{9}$");
    private static final Pattern LANDLINE_DIGITS = Pattern.compile("^(0\\d{9,11})$");
    private static final Pattern LANDLINE_WITH_DASH = Pattern.compile("^0\\d{2,3}-\\d{7,8}$");

    /**
     * 去掉所有非数字字符（用于存储）
     */
    public static String clean(String raw) {
        if (raw == null) {
            return null;
        }
        String s = raw.trim()
                .replaceAll("\\s+", "")
                .replaceAll("[()（）\\-－.]", "");
        return s.isEmpty() ? null : s;
    }

    /**
     * 是否为空（null 或只包含空白/分隔符）
     */
    public static boolean isBlank(String raw) {
        return clean(raw) == null;
    }

    /**
     * 是否合法号码：手机号 11 位；或 0 开头的固话（带/不带横杠）
     */
    public static boolean isValid(String raw) {
        if (isBlank(raw)) {
            return false;
        }
        String rawTrim = raw.trim();
        if (LANDLINE_WITH_DASH.matcher(rawTrim).matches()) {
            return true;
        }
        String s = clean(rawTrim);
        return MOBILE.matcher(s).matches() || LANDLINE_DIGITS.matcher(s).matches();
    }

    /**
     * 是否为中国大陆手机号
     */
    public static boolean isMobile(String raw) {
        String s = clean(raw);
        return s != null && MOBILE.matcher(s).matches();
    }

    /**
     * 校验并返回规范化后的号码；不合法时抛出 IllegalArgumentException
     */
    public static String normalizeOrThrow(String raw, String fieldName) {
        if (!isValid(raw)) {
            throw new IllegalArgumentException(fieldName + "格式不正确：手机号应为 11 位数字，固定电话请填写区号，如 027-12345678");
        }
        return clean(raw);
    }

    /**
     * 显示用：手机号脱敏 138****8000；固话原样返回
     */
    public static String mask(String raw) {
        String s = clean(raw);
        if (s == null) {
            return null;
        }
        if (s.length() == 11) {
            return s.substring(0, 3) + "****" + s.substring(7);
        }
        return s;
    }
}

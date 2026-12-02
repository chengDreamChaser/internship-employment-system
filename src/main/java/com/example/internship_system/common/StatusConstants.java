package com.example.internship_system.common;

/**
 * 审核状态常量：0 待审核、1 已通过、2 已驳回
 */
public final class StatusConstants {

    private StatusConstants() {
    }

    public static final int PENDING = 0;
    public static final int APPROVED = 1;
    public static final int REJECTED = 2;

    public static String label(Integer status) {
        if (status == null) return "未提交";
        return switch (status) {
            case PENDING -> "待审核";
            case APPROVED -> "已通过";
            case REJECTED -> "已驳回";
            default -> "未知";
        };
    }
}

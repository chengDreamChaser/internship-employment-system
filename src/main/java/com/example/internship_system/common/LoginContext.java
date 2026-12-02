package com.example.internship_system.common;

import io.jsonwebtoken.Claims;

/**
 * 当前请求的登录用户信息（从 JWT 中解析后放到 ThreadLocal）
 */
public final class LoginContext {

    public static class CurrentUser {
        private final String role;
        private final String no;
        private final String name;

        public CurrentUser(String role, String no, String name) {
            this.role = role;
            this.no = no;
            this.name = name;
        }

        public String getRole() { return role; }
        public String getNo() { return no; }
        public String getName() { return name; }

        public boolean isAdmin() {
            return "admin".equals(role);
        }

        public boolean isTeacher() {
            return "teacher".equals(role) || "admin".equals(role);
        }

        public boolean isStudent() {
            return "student".equals(role);
        }
    }

    private static final ThreadLocal<CurrentUser> HOLDER = new ThreadLocal<>();

    private LoginContext() {
    }

    public static void set(CurrentUser user) {
        HOLDER.set(user);
    }

    public static CurrentUser get() {
        return HOLDER.get();
    }

    /** 取不到登录信息时返回一个“系统”用户，避免空指针 */
    public static CurrentUser getOrDefault() {
        CurrentUser u = HOLDER.get();
        return u != null ? u : new CurrentUser("system", "system", "系统");
    }

    public static void setFromClaims(Claims claims) {
        if (claims == null) {
            HOLDER.remove();
            return;
        }
        HOLDER.set(new CurrentUser(
                String.valueOf(claims.get("role")),
                String.valueOf(claims.get("no")),
                String.valueOf(claims.get("name"))));
    }

    public static void clear() {
        HOLDER.remove();
    }
}

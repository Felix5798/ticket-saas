package org.example.security;

/**
 * 当前登录用户上下文（请求线程内）。
 */
public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<LoginUser>();

    private UserContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }

    /**
     * 公共方法：获取当前登录用户的租户ID。
     */
    public static Long getCurrentTenantId() {
        LoginUser user = HOLDER.get();
        if (user == null || user.getTenantId() == null) {
            throw new IllegalStateException("未登录或租户信息缺失");
        }
        return user.getTenantId();
    }

    /**
     * 公共方法：获取当前登录用户。
     */
    public static LoginUser getCurrentUser() {
        LoginUser user = HOLDER.get();
        if (user == null) {
            throw new IllegalStateException("未登录");
        }
        return user;
    }

    public static class LoginUser {
        private Long userId;
        private String email;
        private Long tenantId;
        private String tenantName;
        private String accountType;
        private String displayName;

        public Long getUserId() {
            return userId;
        }

        public void setUserId(Long userId) {
            this.userId = userId;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public Long getTenantId() {
            return tenantId;
        }

        public void setTenantId(Long tenantId) {
            this.tenantId = tenantId;
        }

        public String getTenantName() {
            return tenantName;
        }

        public void setTenantName(String tenantName) {
            this.tenantName = tenantName;
        }

        public String getAccountType() {
            return accountType;
        }

        public void setAccountType(String accountType) {
            this.accountType = accountType;
        }

        public String getDisplayName() {
            return displayName;
        }

        public void setDisplayName(String displayName) {
            this.displayName = displayName;
        }
    }
}

package com.tea.garden.common;

/**
 * 当前请求的登录用户上下文（ThreadLocal）。
 *
 * 角色口径与需求文档 1.3 一致：
 * operator 茶园运营 / farmer 茶农 / adopter 游客·认养人
 */
public class UserContext {
    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    public static void set(LoginUser u) { HOLDER.set(u); }
    public static LoginUser get() { return HOLDER.get(); }
    public static Long id() { LoginUser u = HOLDER.get(); return u == null ? null : u.getId(); }
    public static String role() { LoginUser u = HOLDER.get(); return u == null ? null : u.getRoleCode(); }
    public static String name() { LoginUser u = HOLDER.get(); return u == null ? "" : u.getRealName(); }
    public static void clear() { HOLDER.remove(); }

    /** 角色校验，不匹配抛 403 */
    public static void requireRole(String... roles) {
        String r = role();
        for (String x : roles) {
            if (x.equals(r)) return;
        }
        throw new BizException(403, "无权访问该资源");
    }

    public static boolean isOperator() { return "operator".equals(role()); }
    public static boolean isFarmer() { return "farmer".equals(role()); }
    public static boolean isAdopter() { return "adopter".equals(role()); }

    /** 后台两种角色（茶园运营 / 茶农）走管理端布局 */
    public static boolean isBackOffice() { return isOperator() || isFarmer(); }
}

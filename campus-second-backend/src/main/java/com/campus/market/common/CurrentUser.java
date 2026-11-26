package com.campus.market.common;

import com.campus.market.interceptor.AuthInterceptor;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 当前登录用户（由 AuthInterceptor 解析 JWT 后放进 request 的三条信息构造）。
 *
 * <p>控制器和 Service 统一用这个对象判权限，不要再各自写 {@code role == 1} 这种魔法值，
 * 也不要再每个 Controller 复制一遍 checkAdmin。
 *
 * <p>典型用法：
 * <pre>
 * CurrentUser user = CurrentUser.from(request).requireManage(); // 已登录才放行
 * productService.listManageProducts(user, ...);                 // 传进去做数据范围过滤
 * </pre>
 */
public record CurrentUser(Long id, Integer role) {

    /** 从 request 里取出拦截器写入的登录信息，同时校验确实已登录。 */
    public static CurrentUser from(HttpServletRequest request) {
        Long id = (Long) request.getAttribute(AuthInterceptor.CURRENT_USER_ID);
        Integer role = (Integer) request.getAttribute(AuthInterceptor.CURRENT_USER_ROLE);
        if (id == null) {
            throw new BusinessException(BusinessException.CODE_UNAUTHORIZED, "未登录");
        }
        return new CurrentUser(id, role);
    }

    /** 学生（买卖一体）。 */
    public boolean isStudent() {
        return RoleConstants.isStudent(role);
    }

    public boolean isAdmin() {
        return RoleConstants.isAdmin(role);
    }

    /**
     * 要求管理员权限，否则抛 403。
     * 用于「管理用户」「闲置审核」「系统配置」这类平台事务。
     */
    public CurrentUser requireAdmin() {
        if (!isAdmin()) {
            throw new BusinessException(BusinessException.CODE_FORBIDDEN, "需要管理员权限");
        }
        return this;
    }

    /**
     * 要求已登录才能进后台，否则抛 403。返回自身，方便链式调用。
     * 学生买卖一体，所以学生和管理员共用后台，只在菜单和数据范围上区分。
     */
    public CurrentUser requireManage() {
        if (!RoleConstants.canManage(role)) {
            throw new BusinessException(BusinessException.CODE_FORBIDDEN, "请先登录");
        }
        return this;
    }

    /**
     * 要求学生权限，否则抛 403。
     * 用于「发布闲置」「下单」「我的摊位」这类真实交易动作——管理员不参与买卖，所以不在其列。
     */
    public CurrentUser requireStudent() {
        if (!isStudent()) {
            throw new BusinessException(BusinessException.CODE_FORBIDDEN, "管理员账号不能参与交易");
        }
        return this;
    }

    /**
     * 数据归属过滤值，用于「学生只看自己的，管理员看全部」。
     *
     * @return 学生返回自己的用户 id；管理员返回 null，表示不加归属条件
     */
    public Long ownerScope() {
        return isStudent() ? id : null;
    }
}

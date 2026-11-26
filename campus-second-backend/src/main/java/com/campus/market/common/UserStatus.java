package com.campus.market.common;

/**
 * 账号状态。管理员在「用户管理」里禁用违规账号，被禁用的账号不能登录，
 * 已登录的也会立刻失效（见 AuthInterceptor）。
 *
 * <p>禁用是「保留账号和数据、暂时不让用」；要彻底移除得走软删除，
 * 两者别混。
 */
public final class UserStatus {

    /** 已禁用：不能登录，持有中的 token 也立刻失效 */
    public static final int DISABLED = 0;

    /** 正常 */
    public static final int NORMAL = 1;

    private UserStatus() {
    }

    /**
     * null 视为正常：加这个字段之前建的老账号没有状态，
     * 不能因为多了一个字段就把人挡在门外。
     */
    public static boolean isNormal(Integer status) {
        return status == null || status == NORMAL;
    }

    /** 只接受 0/1，避免前端传个 7 进来把账号弄成第三种状态 */
    public static boolean isValid(Integer status) {
        return status != null && (status == DISABLED || status == NORMAL);
    }

    /** 是否已禁用。用于「封禁摊位时顺带下架商品」这类联动判断。 */
    public static boolean isDisabled(Integer status) {
        return status != null && status == DISABLED;
    }
}

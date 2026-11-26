package com.campus.market.common;

/**
 * 用户角色。数据库 user.role 存的就是这几个值。
 * 前端 前端/src/utils/constants.js 里的 ROLES 要和这里保持一致。
 *
 * <p>校园二手平台只有两种身份，学生买卖一体：同一个账号既能下单买别人的闲置，
 * 也能直接发布自己的闲置，不需要再单独申请卖家资格。管理员只做平台管理，
 * 自己不发布商品、也不参与交易。
 */
public final class RoleConstants {

    /** 学生：浏览、下单、发布闲置、管理自己的商品与订单 */
    public static final int USER = 0;

    /** 管理员：用户管理、闲置审核、订单纠纷、楼栋/公告等平台配置 */
    public static final int ADMIN = 1;

    private RoleConstants() {
    }

    public static boolean isAdmin(Integer role) {
        return role != null && role == ADMIN;
    }

    public static boolean isStudent(Integer role) {
        return role != null && role == USER;
    }

    /**
     * 能否进入后台：学生进「我的闲置」，管理员进「管理后台」，两者共用同一套后台路由。
     * 只要已登录就成立，未登录由拦截器挡掉。
     */
    public static boolean canManage(Integer role) {
        return role != null;
    }
}

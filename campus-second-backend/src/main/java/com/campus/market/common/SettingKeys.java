package com.campus.market.common;

import java.util.List;

/**
 * 平台基础参数的参数名。
 *
 * <p>和数据库 platform_setting.setting_key 一一对应，别在别处写字符串字面量；
 * 初始化数据见 后端/sql/init_db.sql 第六节。
 */
public final class SettingKeys {

    public static final String SITE_NAME = "site_name";
    public static final String SITE_SLOGAN = "site_slogan";
    public static final String SERVICE_PHONE = "service_phone";
    public static final String SERVICE_EMAIL = "service_email";

    /** 管理员重置用户密码时用的默认密码：只在服务端读，不给前台 */
    public static final String DEFAULT_PASSWORD = "default_password";

    /** 兜底默认密码：参数表里没配或没这个键时用它，保证重置功能不会因为少一条数据失败 */
    public static final String FALLBACK_PASSWORD = "123456";

    /** 可以公开给前台的参数，其余（比如默认密码）只在管理端可见 */
    public static final List<String> PUBLIC_KEYS =
            List.of(SITE_NAME, SITE_SLOGAN, SERVICE_PHONE, SERVICE_EMAIL);

    private SettingKeys() {
    }
}

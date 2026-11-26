package com.campus.market.service;

import com.campus.market.common.CurrentUser;
import com.campus.market.entity.PlatformSetting;

import java.util.List;
import java.util.Map;

/**
 * 平台基础参数（键值对）。参数名见 com.campus.market.common.SettingKeys。
 */
public interface SettingService {

    /** 管理端：全部参数，含默认密码这类不该外泄的。 */
    List<PlatformSetting> listAll(CurrentUser operator);

    /**
     * 管理端：批量保存。只接受 SettingKeys 里登记过的参数名，
     * 传别的键直接报错，免得前端写错一个字就在库里留下一堆没人认识的配置。
     */
    List<PlatformSetting> saveAll(CurrentUser operator, Map<String, String> values);

    /** 前台：只返回可以公开的参数（站点名、标语、客服方式）。 */
    Map<String, String> publicSettings();

    /** 取单个参数，没有配置或值为空时返回兜底值。 */
    String get(String key, String fallback);

    /** 管理员重置用户密码时用的默认密码。 */
    String getDefaultPassword();
}

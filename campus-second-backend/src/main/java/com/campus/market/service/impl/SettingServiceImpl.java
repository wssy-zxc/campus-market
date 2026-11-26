package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.market.common.BusinessException;
import com.campus.market.common.CurrentUser;
import com.campus.market.common.SettingKeys;
import com.campus.market.entity.PlatformSetting;
import com.campus.market.mapper.PlatformSettingMapper;
import com.campus.market.service.SettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class SettingServiceImpl implements SettingService {

    /** 允许存在的参数名，改配置只能改这些键 */
    private static final Set<String> ALLOWED_KEYS = Set.of(
            SettingKeys.SITE_NAME,
            SettingKeys.SITE_SLOGAN,
            SettingKeys.SERVICE_PHONE,
            SettingKeys.SERVICE_EMAIL,
            SettingKeys.DEFAULT_PASSWORD);

    private final PlatformSettingMapper settingMapper;

    @Override
    public List<PlatformSetting> listAll(CurrentUser operator) {
        operator.requireAdmin();
        return settingMapper.selectList(new LambdaQueryWrapper<PlatformSetting>()
                .orderByAsc(PlatformSetting::getId));
    }

    @Override
    public List<PlatformSetting> saveAll(CurrentUser operator, Map<String, String> values) {
        operator.requireAdmin();
        if (values == null || values.isEmpty()) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "没有要保存的参数");
        }

        for (Map.Entry<String, String> entry : values.entrySet()) {
            String key = entry.getKey();
            if (!ALLOWED_KEYS.contains(key)) {
                throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "不认识的参数：" + key);
            }
            String value = entry.getValue() == null ? "" : entry.getValue().trim();
            if (SettingKeys.DEFAULT_PASSWORD.equals(key) && value.isEmpty()) {
                throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "默认密码不能为空");
            }

            PlatformSetting exist = findByKey(key);
            if (exist == null) {
                // 参数表被手工清过才有可能走到这里，补一条，别让保存直接失败
                PlatformSetting created = new PlatformSetting();
                created.setSettingKey(key);
                created.setSettingValue(value);
                settingMapper.insert(created);
            } else {
                exist.setSettingValue(value);
                settingMapper.updateById(exist);
            }
        }
        return listAll(operator);
    }

    @Override
    public Map<String, String> publicSettings() {
        Map<String, String> result = new LinkedHashMap<>();
        settingMapper.selectList(new LambdaQueryWrapper<PlatformSetting>()
                        .in(PlatformSetting::getSettingKey, SettingKeys.PUBLIC_KEYS))
                .forEach(s -> result.put(s.getSettingKey(), s.getSettingValue()));
        return result;
    }

    @Override
    public String get(String key, String fallback) {
        PlatformSetting setting = findByKey(key);
        String value = setting == null ? null : setting.getSettingValue();
        return (value == null || value.isBlank()) ? fallback : value;
    }

    @Override
    public String getDefaultPassword() {
        return get(SettingKeys.DEFAULT_PASSWORD, SettingKeys.FALLBACK_PASSWORD);
    }

    private PlatformSetting findByKey(String key) {
        return settingMapper.selectOne(new LambdaQueryWrapper<PlatformSetting>()
                .eq(PlatformSetting::getSettingKey, key)
                .last("LIMIT 1"));
    }
}

package com.campus.market.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 平台基础参数（键值对）。
 *
 * <p>参数名见 {@link com.campus.market.common.SettingKeys}，别在代码里写字符串字面量。
 * 其中 default_password 只在服务端用，不会通过任何公开接口返回。
 */
@Data
@TableName("platform_setting")
public class PlatformSetting {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String settingKey;
    private String settingValue;
    private String remark;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}

package com.campus.market.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户。校园二手平台只有学生和管理员两种角色，学生买卖一体——
 * 同一个账号既能下单买别人的闲置，也能直接发布自己的闲置。
 */
@Data
@TableName("user")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String password;
    /** 手机号，注册必填，也是校园里买卖双方互相联系的方式 */
    private String phone;
    /** 角色，取值见 {@link com.campus.market.common.RoleConstants}：0-学生，1-管理员 */
    private Integer role;
    /** 账号状态，取值见 {@link com.campus.market.common.UserStatus}。被禁用的账号不能登录。 */
    private Integer status;
    private String avatar;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}

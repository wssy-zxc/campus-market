package com.campus.market.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 注册入参。校园二手平台只有学生和管理员两种身份，学生买卖一体，
 * 所以注册时不再让用户选「买家/卖家」——注册即学生，直接就能发布闲置。
 * 管理员账号只能由已有管理员在后台建，不支持自助注册。
 *
 * <p>手机号必填：校园交易是当面交付，买卖双方要靠手机号约时间地点。
 */
@Data
public class RegisterRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 2, max = 20, message = "用户名长度2-20个字符")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度6-20个字符")
    private String password;

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;
}

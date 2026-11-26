package com.campus.market.dto.response;

import com.campus.market.entity.User;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理端「用户管理」列表/详情用的用户视图。
 *
 * <p>刻意不返回 password。学生自己改资料在「个人中心」里做，
 * 这里只给管理员看账号本身的状态。
 */
@Data
public class UserAdminVO {

    private Long id;
    private String username;
    private String phone;
    private Integer role;
    /** 账号状态，见 com.campus.market.common.UserStatus */
    private Integer status;
    private String avatar;
    private LocalDateTime createdAt;

    public static UserAdminVO of(User user) {
        UserAdminVO vo = new UserAdminVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setPhone(user.getPhone());
        vo.setRole(user.getRole());
        vo.setStatus(user.getStatus());
        vo.setAvatar(user.getAvatar());
        vo.setCreatedAt(user.getCreatedAt());
        return vo;
    }
}

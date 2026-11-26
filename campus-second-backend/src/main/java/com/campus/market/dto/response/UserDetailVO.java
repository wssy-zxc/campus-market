package com.campus.market.dto.response;

import com.campus.market.entity.User;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 管理员在用户管理里点「详情」看到的东西：账号本身 + 一点交易概况。
 * 不包含密码。
 */
@Data
public class UserDetailVO {

    private Long id;
    private String username;
    private String phone;
    private Integer role;
    private Integer status;
    private String avatar;
    private LocalDateTime createdAt;

    /** 该用户下过的订单数 */
    private long orderCount;
    /** 累计消费（只算付过款的订单） */
    private BigDecimal totalSpent;

    public static UserDetailVO of(User user) {
        UserDetailVO vo = new UserDetailVO();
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

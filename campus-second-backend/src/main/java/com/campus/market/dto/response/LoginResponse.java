package com.campus.market.dto.response;

import com.campus.market.entity.User;
import lombok.Data;

@Data
public class LoginResponse {

    private String token;

    private UserInfo user;

    @Data
    public static class UserInfo {
        private Long id;
        private String username;
        private Integer role;
        private String phone;
        private String avatar;

        public static UserInfo of(User user) {
            UserInfo info = new UserInfo();
            info.setId(user.getId());
            info.setUsername(user.getUsername());
            info.setRole(user.getRole());
            info.setPhone(user.getPhone());
            info.setAvatar(user.getAvatar());
            return info;
        }
    }

    public static LoginResponse of(String token, User user) {
        LoginResponse resp = new LoginResponse();
        resp.setToken(token);
        resp.setUser(UserInfo.of(user));
        return resp;
    }
}

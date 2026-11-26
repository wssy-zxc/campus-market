package com.campus.market.interceptor;

import com.campus.market.common.UserStatus;
import com.campus.market.entity.User;
import com.campus.market.mapper.UserMapper;
import com.campus.market.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 登录拦截器：校验 Authorization 头里的 JWT，把用户 id 和角色放进 request，
 * 后面由 {@code com.campus.market.common.CurrentUser} 取出来用。
 *
 * <p>校验 token 之外还会查一次库，为的是两件 token 本身做不到的事：
 * 被禁用的账号要立刻失效（不然管理员禁了人，对方手里的 token 还能用到过期），
 * 以及角色取最新值（管理员改了角色，不用等对方重新登录）。
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    /** request attribute 名，CurrentUser.from() 会读这两个 */
    public static final String CURRENT_USER_ID = "currentUserId";
    public static final String CURRENT_USER_ROLE = "currentUserRole";

    private static final int CODE_UNAUTHORIZED = 10002;

    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 跨域预检请求直接放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return reject(response, "未登录");
        }

        String token = header.substring(7);
        if (!jwtUtil.validateToken(token)) {
            return reject(response, "登录已过期");
        }

        Claims claims = jwtUtil.parseToken(token);
        Long userId = Long.parseLong(claims.getSubject());

        User user = userMapper.selectById(userId);
        if (user == null || user.getDeletedAt() != null) {
            return reject(response, "登录已失效，请重新登录");
        }
        // 被禁用的账号立刻失效
        if (!UserStatus.isNormal(user.getStatus())) {
            return reject(response, "账号已被禁用，请联系管理员");
        }

        request.setAttribute(CURRENT_USER_ID, userId);
        request.setAttribute(CURRENT_USER_ROLE, user.getRole());
        return true;
    }

    private boolean reject(HttpServletResponse response, String message) throws Exception {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":" + CODE_UNAUTHORIZED + ",\"message\":\"" + message + "\"}");
        return false;
    }
}

package com.campus.market.controller;

import com.campus.market.common.CurrentUser;
import com.campus.market.common.PageResult;
import com.campus.market.common.Result;
import com.campus.market.dto.request.StatusRequest;
import com.campus.market.dto.response.UserAdminVO;
import com.campus.market.dto.response.UserDetailVO;
import com.campus.market.dto.response.UserStatsVO;
import com.campus.market.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户管理（平台侧）。整个 Controller 只对管理员开放。
 *
 * <p>这里管的是账号本身：看信息、启用/禁用、重置密码。
 * 改资料、改角色、卖家入驻审核都不在这个页面上——卖家的资料归「摊位管理」。
 */
@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
public class UserAdminController {

    private final UserService userService;

    /** 用户/卖家列表。可按用户名手机号搜索、按角色筛选。 */
    @GetMapping
    public Result<PageResult<UserAdminVO>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer role,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireAdmin();
        return Result.success(userService.listUsers(operator, keyword, role, page, size));
    }

    /**
     * 分类统计：各类角色分别有多少人。前端拿它填顶部的分类标签，
     * 管理员一眼能看出平台里买家、卖家各有多少。
     */
    @GetMapping("/stats")
    public Result<UserStatsVO> stats(@RequestParam(required = false) String keyword,
                                     HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireAdmin();
        return Result.success(userService.countUsers(operator, keyword));
    }

    /** 用户详情：账号信息 + 订单数 + 累计消费。 */
    @GetMapping("/{id}")
    public Result<UserDetailVO> detail(@PathVariable Long id, HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireAdmin();
        return Result.success(userService.getUserDetail(operator, id));
    }

    /** 重置密码为平台默认密码，返回新密码给管理员转告用户。 */
    @PutMapping("/{id}/password")
    public Result<String> resetPassword(@PathVariable Long id, HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireAdmin();
        return Result.success(userService.resetPassword(operator, id));
    }

    /** 启用(1) / 禁用(0)。违规了禁用账号；情节严重再用重置密码收回账号。 */
    @PutMapping("/{id}/status")
    public Result<UserAdminVO> setStatus(@PathVariable Long id,
                                         @Valid @RequestBody StatusRequest body,
                                         HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireAdmin();
        return Result.success(userService.setStatus(operator, id, body));
    }
}

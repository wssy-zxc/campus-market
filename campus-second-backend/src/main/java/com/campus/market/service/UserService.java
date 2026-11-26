package com.campus.market.service;

import com.campus.market.common.CurrentUser;
import com.campus.market.common.PageResult;
import com.campus.market.dto.request.LoginRequest;
import com.campus.market.dto.request.RegisterRequest;
import com.campus.market.dto.request.StatusRequest;
import com.campus.market.dto.request.UpdatePasswordRequest;
import com.campus.market.dto.request.UpdateProfileRequest;
import com.campus.market.dto.response.LoginResponse;
import com.campus.market.dto.response.UserAdminVO;
import com.campus.market.dto.response.UserDetailVO;
import com.campus.market.dto.response.UserStatsVO;
import com.campus.market.entity.User;

/** 注册、登录，以及管理端的用户管理（查看信息、启用/禁用、重置密码）。 */
public interface UserService {

    // ---- 注册登录 ----

    /**
     * 注册。
     * 普通用户注册即可用；卖家注册后进入「待审核」，不签发 token，
     * 要等管理员在「摊位管理」里同意才能登录。
     */
    LoginResponse register(RegisterRequest request);

    LoginResponse login(LoginRequest request);

    /** 根据用户 id 返回用户（用于 /users/me 等）。 */
    User getById(Long id);

    /** 更新头像，返回新的头像地址。 */
    String updateAvatar(Long userId, String avatar);

    // ---- 买家自己维护账号 ----

    /**
     * 修改个人资料（用户名、手机号）。用户名仍要唯一，手机号填了也要唯一。
     *
     * @return 更新后的用户信息，前端直接覆盖本地缓存，不用重新登录
     */
    LoginResponse.UserInfo updateProfile(Long userId, UpdateProfileRequest request);

    /**
     * 修改密码。先验原密码。
     *
     * <p>改完 token 不作废（token 里只有 id/role），但前端会引导重新登录一次，
     * 免得别人拿着旧会话继续用。
     */
    void updatePassword(Long userId, UpdatePasswordRequest request);

    // ---- 管理端：用户管理（仅管理员）----

    /**
     * 用户列表。管理员专用。
     *
     * @param keyword 用户名或手机号模糊匹配，可为空
     * @param role    角色筛选，可为空表示全部
     */
    PageResult<UserAdminVO> listUsers(CurrentUser operator, String keyword, Integer role, int page, int size);

    /**
     * 分类统计：各类角色分别有多少人。和列表共用同一套搜索条件。
     *
     * @param keyword 用户名或手机号模糊匹配，可为空
     */
    UserStatsVO countUsers(CurrentUser operator, String keyword);

    /**
     * 启用/禁用账号。违规了就把账号禁掉——账号和数据都留着，随时能启用回来。
     */
    UserAdminVO setStatus(CurrentUser operator, Long id, StatusRequest request);

    /** 用户详情：账号信息 + 订单数 + 累计消费，管理员点「详情」时看。 */
    UserDetailVO getUserDetail(CurrentUser operator, Long id);

    /**
     * 把密码重置为平台默认密码（参数表里的 default_password）。
     * 违规情节严重、需要立刻收回账号时用；日常封禁还是走 setStatus。
     *
     * @return 重置后的明文密码，管理员看到后转告用户；库里存的仍是 BCrypt 密文
     */
    String resetPassword(CurrentUser operator, Long id);
}

package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.campus.market.common.AuditStatus;
import com.campus.market.common.BusinessException;
import com.campus.market.common.CurrentUser;
import com.campus.market.common.PageResult;
import com.campus.market.common.RoleConstants;
import com.campus.market.common.UserStatus;
import com.campus.market.dto.request.LoginRequest;
import com.campus.market.dto.request.RegisterRequest;
import com.campus.market.dto.request.StatusRequest;
import com.campus.market.dto.request.UpdatePasswordRequest;
import com.campus.market.dto.request.UpdateProfileRequest;
import com.campus.market.dto.response.LoginResponse;
import com.campus.market.dto.response.UserAdminVO;
import com.campus.market.dto.response.UserDetailVO;
import com.campus.market.dto.response.UserStatsVO;
import com.campus.market.entity.Product;
import com.campus.market.entity.User;
import com.campus.market.mapper.OrderMapper;
import com.campus.market.mapper.ProductMapper;
import com.campus.market.mapper.UserMapper;
import com.campus.market.service.SettingService;
import com.campus.market.service.UserService;
import com.campus.market.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    /** 默认头像：前端 public 目录下的占位图（新用户/老用户无头像时兜底）。 */
    private static final String DEFAULT_AVATAR = "/default-avatar.svg";

    private final UserMapper userMapper;
    private final OrderMapper orderMapper;
    private final ProductMapper productMapper;
    private final JwtUtil jwtUtil;
    private final SettingService settingService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    // ==================== 注册登录 ====================

    @Override
    public LoginResponse register(RegisterRequest request) {
        // 用户名不能重复
        if (existsBy(User::getUsername, request.getUsername())) {
            throw new BusinessException("用户名已存在");
        }
        // 手机号注册必填，也不允许重复
        if (existsBy(User::getPhone, request.getPhone())) {
            throw new BusinessException("手机号已注册");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPhone(request.getPhone());
        // 学生买卖一体：注册就是学生，既能买也能发闲置，不用再单独申请卖家
        user.setRole(RoleConstants.USER);
        user.setStatus(UserStatus.NORMAL);
        user.setAvatar(DEFAULT_AVATAR);
        userMapper.insert(user);

        // 注册完直接签发 token，前端拿到就是已登录状态
        return LoginResponse.of(jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole()), user);
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, request.getUsername())
                .isNull(User::getDeletedAt));

        // 用户不存在和密码错误返回同一句提示，避免暴露账号是否存在
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }

        // 被禁用的账号直接不给进。null 视为正常，理由同下面那条。
        if (!UserStatus.isNormal(user.getStatus())) {
            throw new BusinessException(BusinessException.CODE_FORBIDDEN, "账号已被禁用，请联系管理员");
        }

        // 老用户（改造前注册）没有头像，补默认值
        if (user.getAvatar() == null || user.getAvatar().isEmpty()) {
            user.setAvatar(DEFAULT_AVATAR);
            userMapper.updateById(user);
        }

        return LoginResponse.of(jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole()), user);
    }

    @Override
    public User getById(Long id) {
        User user = userMapper.selectById(id);
        if (user == null || user.getDeletedAt() != null) {
            throw new BusinessException(BusinessException.CODE_NOT_FOUND, "用户不存在");
        }
        return user;
    }

    @Override
    public String updateAvatar(Long userId, String avatar) {
        if (avatar == null || avatar.isBlank()) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "头像地址不能为空");
        }
        User user = getById(userId);
        user.setAvatar(avatar);
        userMapper.updateById(user);
        return avatar;
    }

    // ==================== 管理端：用户管理 ====================

    @Override
    public PageResult<UserAdminVO> listUsers(CurrentUser operator, String keyword, Integer role,
                                              int page, int size) {
        operator.requireAdmin();

        LambdaQueryWrapper<User> wrapper = keywordScope(keyword)
                .eq(role != null, User::getRole, role);

        // 本项目没有装配分页插件，分页靠「先 count 再 LIMIT」，和 ProductServiceImpl 保持一致
        long total = userMapper.selectCount(wrapper);
        wrapper.orderByDesc(User::getId)
                .last("LIMIT " + offset(page, size) + ", " + size);

        List<UserAdminVO> list = userMapper.selectList(wrapper).stream().map(UserAdminVO::of).toList();
        return PageResult.of(list, total, page, size);
    }

    @Override
    public UserStatsVO countUsers(CurrentUser operator, String keyword) {
        operator.requireAdmin();

        UserStatsVO stats = new UserStatsVO();
        stats.setTotal(countByRole(keyword, null));
        stats.setUserCount(countByRole(keyword, RoleConstants.USER));
        stats.setAdminCount(countByRole(keyword, RoleConstants.ADMIN));
        // 发布过闲置的学生：「至少还挂着一件闲置」的人数
        stats.setPublisherCount(countPublishers(keyword));
        // 还剩多少件闲置没审，管理员一眼看到要处理的工作量
        stats.setPendingAudit(productMapper.selectCount(new LambdaQueryWrapper<Product>()
                .isNull(Product::getDeletedAt)
                .eq(Product::getAuditStatus, AuditStatus.PENDING)));
        return stats;
    }

    /** role 为 null 表示不限角色，用来数总数。 */
    private long countByRole(String keyword, Integer role) {
        return userMapper.selectCount(keywordScope(keyword).eq(role != null, User::getRole, role));
    }

    /** 至少发布过一件闲置（自己名下还有闲置）的人数。 */
    private long countPublishers(String keyword) {
        return userMapper.selectCount(keywordScope(keyword)
                .eq(User::getRole, RoleConstants.USER)
                .inSql(User::getId, "SELECT DISTINCT owner_id FROM product WHERE deleted_at IS NULL"));
    }

    /**
     * 搜索条件。列表和分类统计共用一份，否则标签上的数字和列表里的人数会对不上。
     * 手机号可能为 null，like 不会匹配到它，不用额外处理。
     */
    private LambdaQueryWrapper<User> keywordScope(String keyword) {
        return new LambdaQueryWrapper<User>()
                .isNull(User::getDeletedAt)
                .and(hasText(keyword), w -> w
                        .like(User::getUsername, keyword.trim())
                        .or()
                        .like(User::getPhone, keyword.trim()));
    }

    @Override
    public UserAdminVO setStatus(CurrentUser operator, Long id, StatusRequest request) {
        operator.requireAdmin();

        Integer status = request.getStatus();
        if (!UserStatus.isValid(status)) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "状态只能是正常或禁用");
        }

        User target = getById(id);

        // 管理员账号不进用户管理，禁用同理——否则两个管理员互相禁一下，
        // 平台就没人能管了。
        if (RoleConstants.isAdmin(target.getRole())) {
            throw new BusinessException(BusinessException.CODE_FORBIDDEN, "管理员账号不能被禁用");
        }
        // 自己禁自己等于把自己锁在门外，直接挡掉
        if (target.getId().equals(operator.id())) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "不能修改自己的账号状态");
        }

        target.setStatus(status);
        userMapper.updateById(target);
        return UserAdminVO.of(target);
    }

    @Override
    public UserDetailVO getUserDetail(CurrentUser operator, Long id) {
        operator.requireAdmin();
        User target = getById(id);

        UserDetailVO detail = UserDetailVO.of(target);
        detail.setOrderCount(orderMapper.countByUserId(target.getId(), null));
        detail.setTotalSpent(orderMapper.sumPaidAmountByUserId(target.getId()));
        return detail;
    }

    @Override
    public String resetPassword(CurrentUser operator, Long id) {
        operator.requireAdmin();
        User target = getById(id);

        // 和禁用一样：管理员账号不进用户管理，否则两个管理员可以互相改密码
        if (RoleConstants.isAdmin(target.getRole())) {
            throw new BusinessException(BusinessException.CODE_FORBIDDEN, "管理员账号不能在这里重置密码");
        }
        if (target.getId().equals(operator.id())) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "不能重置自己的密码");
        }

        // 默认密码放在平台参数表里，管理员在「系统管理」里能改，不写死在代码里
        String raw = settingService.getDefaultPassword();
        target.setPassword(passwordEncoder.encode(raw));
        userMapper.updateById(target);
        return raw;
    }

    // ==================== 买家自己维护账号 ====================

    @Override
    public LoginResponse.UserInfo updateProfile(Long userId, UpdateProfileRequest request) {
        User user = getById(userId);

        String username = request.getUsername().trim();
        if (!username.equals(user.getUsername())) {
            // 改成别人已用的名字要拦住
            if (existsOther(User::getUsername, username, userId)) {
                throw new BusinessException("用户名已存在");
            }
            user.setUsername(username);
        }

        // 手机号必填，改成别人已用的要拦住
        String phone = request.getPhone() == null ? "" : request.getPhone().trim();
        if (phone.isEmpty()) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "手机号不能为空");
        }
        if (!phone.equals(user.getPhone())) {
            if (existsOther(User::getPhone, phone, userId)) {
                throw new BusinessException("手机号已注册");
            }
            user.setPhone(phone);
        }

        userMapper.updateById(user);
        return LoginResponse.UserInfo.of(user);
    }

    @Override
    public void updatePassword(Long userId, UpdatePasswordRequest request) {
        User user = getById(userId);

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        if (request.getOldPassword().equals(request.getNewPassword())) {
            throw new BusinessException("新密码不能和原密码相同");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userMapper.updateById(user);
    }

    // ==================== 内部工具 ====================
    private boolean existsBy(SFunction<User, ?> column, Object value) {
        return userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(column, value)
                .isNull(User::getDeletedAt)) > 0;
    }

    /** 除自己以外是否已有人占用这个值，改资料时用。 */
    private boolean existsOther(SFunction<User, ?> column, Object value, Long selfId) {
        return userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(column, value)
                .ne(User::getId, selfId)
                .isNull(User::getDeletedAt)) > 0;
    }

    private static int offset(int page, int size) {
        return Math.max(0, (page - 1) * size);
    }

    private boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}

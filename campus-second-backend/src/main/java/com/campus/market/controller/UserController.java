package com.campus.market.controller;

import com.campus.market.common.CurrentUser;
import com.campus.market.common.Result;
import com.campus.market.dto.request.UpdatePasswordRequest;
import com.campus.market.dto.request.UpdateProfileRequest;
import com.campus.market.dto.response.LoginResponse;
import com.campus.market.service.ProductService;
import com.campus.market.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** 当前用户信息与头像。都要求已登录。 */
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final ProductService productService;

    /** 当前登录用户信息（含头像）。 */
    @GetMapping("/me")
    public Result<LoginResponse.UserInfo> me(HttpServletRequest request) {
        Long userId = CurrentUser.from(request).id();
        return Result.success(LoginResponse.UserInfo.of(userService.getById(userId)));
    }

    /** 上传并更新头像。复用商品图片的上传逻辑，返回新头像地址。 */
    @PostMapping("/me/avatar")
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        Long userId = CurrentUser.from(request).id();
        String path = productService.uploadImage(file);
        userService.updateAvatar(userId, path);
        return Result.success(path);
    }

    /** 修改个人资料（用户名、手机号）。返回新的用户信息，前端覆盖本地缓存即可。 */
    @PutMapping("/me")
    public Result<LoginResponse.UserInfo> updateProfile(@Valid @RequestBody UpdateProfileRequest body,
                                                        HttpServletRequest request) {
        return Result.success(userService.updateProfile(CurrentUser.from(request).id(), body));
    }

    /** 修改登录密码，要验原密码。改完前端会引导重新登录。 */
    @PutMapping("/me/password")
    public Result<Void> updatePassword(@Valid @RequestBody UpdatePasswordRequest body,
                                       HttpServletRequest request) {
        userService.updatePassword(CurrentUser.from(request).id(), body);
        return Result.success();
    }
}

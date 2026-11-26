package com.campus.market.controller;

import com.campus.market.common.Result;
import com.campus.market.entity.Announcement;
import com.campus.market.entity.Banner;
import com.campus.market.service.AnnouncementService;
import com.campus.market.service.BannerService;
import com.campus.market.service.SettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 前台要用的平台内容：首页轮播图、公告条、站点名/客服方式。
 * 全部不需要登录，但只返回已经发布、已上线的东西。
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PlatformController {

    private final BannerService bannerService;
    private final AnnouncementService announcementService;
    private final SettingService settingService;

    /** 首页轮播图。没配置时返回空数组，首页自己退回默认横幅。 */
    @GetMapping("/banners")
    public Result<List<Banner>> banners() {
        return Result.success(bannerService.listOnline());
    }

    /** 已发布的公告，置顶排最前。 */
    @GetMapping("/announcements")
    public Result<List<Announcement>> announcements(@RequestParam(defaultValue = "10") int limit) {
        return Result.success(announcementService.listPublished(limit));
    }

    /** 站点名、标语、客服电话/邮箱。默认密码这类参数不会出现在这里。 */
    @GetMapping("/settings")
    public Result<Map<String, String>> settings() {
        return Result.success(settingService.publicSettings());
    }
}

package com.campus.market.controller;

import com.campus.market.common.CurrentUser;
import com.campus.market.common.Result;
import com.campus.market.dto.request.BroadcastRequest;
import com.campus.market.entity.Announcement;
import com.campus.market.entity.Banner;
import com.campus.market.entity.PlatformSetting;
import com.campus.market.service.AnnouncementService;
import com.campus.market.service.BannerService;
import com.campus.market.service.NotificationService;
import com.campus.market.service.SettingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 系统管理（平台侧）。整个 Controller 只对管理员开放。
 *
 * <p>轮播图、平台公告、基础参数、站内消息放在一起——它们都是「配平台本身」，
 * 和用户、闲置这些业务数据不是一类东西。图片上传复用 /admin/upload。
 */
@RestController
@RequestMapping("/api/v1/admin/system")
@RequiredArgsConstructor
public class SystemAdminController {

    private final BannerService bannerService;
    private final AnnouncementService announcementService;
    private final SettingService settingService;
    private final NotificationService notificationService;

    // ---- 轮播图 ----

    @GetMapping("/banners")
    public Result<List<Banner>> listBanners(HttpServletRequest request) {
        return Result.success(bannerService.listAll(operator(request)));
    }

    @PostMapping("/banners")
    public Result<Banner> createBanner(@RequestBody Banner body, HttpServletRequest request) {
        return Result.success(bannerService.create(operator(request), body));
    }

    @PutMapping("/banners/{id}")
    public Result<Banner> updateBanner(@PathVariable Long id,
                                       @RequestBody Banner body,
                                       HttpServletRequest request) {
        return Result.success(bannerService.update(operator(request), id, body));
    }

    @DeleteMapping("/banners/{id}")
    public Result<Void> deleteBanner(@PathVariable Long id, HttpServletRequest request) {
        bannerService.delete(operator(request), id);
        return Result.success();
    }

    // ---- 平台公告 ----

    @GetMapping("/announcements")
    public Result<List<Announcement>> listAnnouncements(HttpServletRequest request) {
        return Result.success(announcementService.listAll(operator(request)));
    }

    @PostMapping("/announcements")
    public Result<Announcement> createAnnouncement(@RequestBody Announcement body,
                                                   HttpServletRequest request) {
        return Result.success(announcementService.create(operator(request), body));
    }

    @PutMapping("/announcements/{id}")
    public Result<Announcement> updateAnnouncement(@PathVariable Long id,
                                                   @RequestBody Announcement body,
                                                   HttpServletRequest request) {
        return Result.success(announcementService.update(operator(request), id, body));
    }

    @DeleteMapping("/announcements/{id}")
    public Result<Void> deleteAnnouncement(@PathVariable Long id, HttpServletRequest request) {
        announcementService.delete(operator(request), id);
        return Result.success();
    }

    // ---- 平台基础参数 ----

    @GetMapping("/settings")
    public Result<List<PlatformSetting>> listSettings(HttpServletRequest request) {
        return Result.success(settingService.listAll(operator(request)));
    }

    /** 批量保存：请求体就是 {参数名: 参数值}，一次提交整页表单。 */
    @PutMapping("/settings")
    public Result<List<PlatformSetting>> saveSettings(@RequestBody Map<String, String> body,
                                                      HttpServletRequest request) {
        return Result.success(settingService.saveAll(operator(request), body));
    }

    // ---- 站内消息推送 ----

    /**
     * 发系统消息。不传 userId 就是全员学生。
     *
     * @return 实际发出去的人数
     */
    @PostMapping("/notifications")
    public Result<Map<String, Integer>> broadcast(@Valid @RequestBody BroadcastRequest body,
                                                  HttpServletRequest request) {
        int count = notificationService.broadcast(operator(request), body);
        return Result.success(Map.of("count", count));
    }

    private CurrentUser operator(HttpServletRequest request) {
        return CurrentUser.from(request).requireAdmin();
    }
}

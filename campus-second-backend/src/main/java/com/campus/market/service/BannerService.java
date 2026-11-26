package com.campus.market.service;

import com.campus.market.common.CurrentUser;
import com.campus.market.entity.Banner;

import java.util.List;

/** 首页轮播图。管理端维护，前台只读上线中的那几张。 */
public interface BannerService {

    List<Banner> listAll(CurrentUser operator);

    Banner create(CurrentUser operator, Banner banner);

    Banner update(CurrentUser operator, Long id, Banner banner);

    void delete(CurrentUser operator, Long id);

    /** 前台：上线中的轮播图，按 sort 升序。没有配置时返回空列表，首页自己退回默认横幅。 */
    List<Banner> listOnline();
}

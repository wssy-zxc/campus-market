package com.campus.market.service;

import com.campus.market.common.CurrentUser;
import com.campus.market.entity.Announcement;

import java.util.List;

/** 平台公告。管理端发布，前台只看已发布的。 */
public interface AnnouncementService {

    List<Announcement> listAll(CurrentUser operator);

    Announcement create(CurrentUser operator, Announcement announcement);

    Announcement update(CurrentUser operator, Long id, Announcement announcement);

    void delete(CurrentUser operator, Long id);

    /** 前台：已发布的公告，置顶的排最前。 */
    List<Announcement> listPublished(int limit);
}

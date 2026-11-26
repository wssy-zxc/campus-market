package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.campus.market.common.BusinessException;
import com.campus.market.common.CurrentUser;
import com.campus.market.entity.Announcement;
import com.campus.market.mapper.AnnouncementMapper;
import com.campus.market.service.AnnouncementService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AnnouncementServiceImpl implements AnnouncementService {

    private static final int PUBLISHED = 1;

    private final AnnouncementMapper announcementMapper;

    @Override
    public List<Announcement> listAll(CurrentUser operator) {
        operator.requireAdmin();
        // 草稿只有管理员看得到，所以这里不做状态过滤
        return announcementMapper.selectList(new LambdaQueryWrapper<Announcement>()
                .isNull(Announcement::getDeletedAt)
                .orderByDesc(Announcement::getIsTop)
                .orderByDesc(Announcement::getId));
    }

    @Override
    public Announcement create(CurrentUser operator, Announcement announcement) {
        operator.requireAdmin();
        validate(announcement);

        announcement.setId(null);
        announcement.setDeletedAt(null);
        if (announcement.getStatus() == null) {
            announcement.setStatus(PUBLISHED);
        }
        if (announcement.getIsTop() == null) {
            announcement.setIsTop(0);
        }
        announcementMapper.insert(announcement);
        return announcement;
    }

    @Override
    public Announcement update(CurrentUser operator, Long id, Announcement announcement) {
        operator.requireAdmin();
        requireAnnouncement(id);
        validate(announcement);

        announcement.setId(id);
        announcementMapper.updateById(announcement);
        return announcementMapper.selectById(id);
    }

    @Override
    public void delete(CurrentUser operator, Long id) {
        operator.requireAdmin();
        requireAnnouncement(id);
        announcementMapper.update(null, new LambdaUpdateWrapper<Announcement>()
                .eq(Announcement::getId, id)
                .set(Announcement::getDeletedAt, LocalDateTime.now()));
    }

    @Override
    public List<Announcement> listPublished(int limit) {
        return announcementMapper.selectList(new LambdaQueryWrapper<Announcement>()
                .isNull(Announcement::getDeletedAt)
                .eq(Announcement::getStatus, PUBLISHED)
                .orderByDesc(Announcement::getIsTop)
                .orderByDesc(Announcement::getId)
                .last("LIMIT " + Math.max(1, limit)));
    }

    private void validate(Announcement announcement) {
        if (announcement.getTitle() == null || announcement.getTitle().isBlank()) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "公告标题不能为空");
        }
        if (announcement.getContent() == null || announcement.getContent().isBlank()) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "公告内容不能为空");
        }
    }

    private void requireAnnouncement(Long id) {
        Announcement announcement = announcementMapper.selectById(id);
        if (announcement == null || announcement.getDeletedAt() != null) {
            throw new BusinessException(BusinessException.CODE_NOT_FOUND, "公告不存在");
        }
    }
}

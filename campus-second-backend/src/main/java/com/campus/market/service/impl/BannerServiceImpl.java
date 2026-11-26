package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.campus.market.common.BusinessException;
import com.campus.market.common.CurrentUser;
import com.campus.market.entity.Banner;
import com.campus.market.mapper.BannerMapper;
import com.campus.market.service.BannerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BannerServiceImpl implements BannerService {

    private static final int ONLINE = 1;

    private final BannerMapper bannerMapper;

    @Override
    public List<Banner> listAll(CurrentUser operator) {
        operator.requireAdmin();
        return bannerMapper.selectList(new LambdaQueryWrapper<Banner>()
                .isNull(Banner::getDeletedAt)
                .orderByAsc(Banner::getSort)
                .orderByDesc(Banner::getId));
    }

    @Override
    public Banner create(CurrentUser operator, Banner banner) {
        operator.requireAdmin();
        validate(banner);

        banner.setId(null);
        banner.setDeletedAt(null);
        if (banner.getStatus() == null) {
            banner.setStatus(ONLINE);
        }
        if (banner.getSort() == null) {
            banner.setSort(0);
        }
        bannerMapper.insert(banner);
        return banner;
    }

    @Override
    public Banner update(CurrentUser operator, Long id, Banner banner) {
        operator.requireAdmin();
        requireBanner(id);
        validate(banner);

        banner.setId(id);
        bannerMapper.updateById(banner);
        return bannerMapper.selectById(id);
    }

    @Override
    public void delete(CurrentUser operator, Long id) {
        operator.requireAdmin();
        requireBanner(id);
        // 软删除：万一以后要查「这张图什么时候下过线」，记录还在
        bannerMapper.update(null, new LambdaUpdateWrapper<Banner>()
                .eq(Banner::getId, id)
                .set(Banner::getDeletedAt, LocalDateTime.now()));
    }

    @Override
    public List<Banner> listOnline() {
        return bannerMapper.selectList(new LambdaQueryWrapper<Banner>()
                .isNull(Banner::getDeletedAt)
                .eq(Banner::getStatus, ONLINE)
                .orderByAsc(Banner::getSort)
                .orderByAsc(Banner::getId));
    }

    private void validate(Banner banner) {
        if (banner.getTitle() == null || banner.getTitle().isBlank()) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "轮播图标题不能为空");
        }
        if (banner.getImage() == null || banner.getImage().isBlank()) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "请先上传轮播图图片");
        }
    }

    private void requireBanner(Long id) {
        Banner banner = bannerMapper.selectById(id);
        if (banner == null || banner.getDeletedAt() != null) {
            throw new BusinessException(BusinessException.CODE_NOT_FOUND, "轮播图不存在");
        }
    }
}

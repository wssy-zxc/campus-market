package com.campus.market.dto.response;

import lombok.Data;

/**
 * 「用户管理」顶部的分类统计。
 *
 * <p>统计跟着搜索关键字走——搜出来的结果里各类占多少，标签上的数字就是多少，
 * 不是全平台的数字。
 */
@Data
public class UserStatsVO {

    private long total;
    /** 学生账号数 */
    private long userCount;
    /** 发布过闲置的学生数（名下至少有一件未删除的商品） */
    private long publisherCount;
    private long adminCount;
    /** 待审核的闲置商品数，页头提示用 */
    private long pendingAudit;
}

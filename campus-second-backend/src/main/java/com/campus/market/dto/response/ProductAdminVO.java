package com.campus.market.dto.response;

import com.campus.market.entity.Product;
import com.campus.market.entity.User;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 后台闲置列表/闲置审核用的视图：闲置本身 + 发布它的学生。
 *
 * <p>实体上只有 owner_id，管理员审核时要看出「这是谁挂出来的」，
 * 不然一屏看下来不知道在跟谁对账。
 */
@Data
public class ProductAdminVO {

    private Long id;
    private String name;
    private String image;
    private BigDecimal price;
    private Integer stock;
    private String category;
    private String description;
    /** 成色/新旧程度：0-全新,1-95新,2-9成新,3-8成新,4-7成新及以下 */
    private Integer productCondition;
    /** 入手价/原价（卖家买来花了多少） */
    private BigDecimal originalPrice;
    /** 交易地点（校内自提点） */
    private String tradePlace;
    /** 是否可小刀：0-不可,1-可 */
    private Integer canBargain;
    /** 上架状态：0-下架，1-上架 */
    private Integer status;
    /** 审核状态，见 AuditStatus */
    private Integer auditStatus;
    /** 驳回原因 */
    private String auditRemark;
    private LocalDateTime auditAt;

    private Long ownerId;
    /** 发布这件闲置的学生用户名 */
    private String sellerName;
    /** 发布者的手机号，方便管理员联系 */
    private String sellerPhone;

    private LocalDateTime createdAt;

    public static ProductAdminVO of(Product product, User owner) {
        ProductAdminVO vo = new ProductAdminVO();
        vo.setId(product.getId());
        vo.setName(product.getName());
        vo.setImage(product.getImage());
        vo.setPrice(product.getPrice());
        vo.setStock(product.getStock());
        vo.setCategory(product.getCategory());
        vo.setDescription(product.getDescription());
        vo.setProductCondition(product.getProductCondition());
        vo.setOriginalPrice(product.getOriginalPrice());
        vo.setTradePlace(product.getTradePlace());
        vo.setCanBargain(product.getCanBargain());
        vo.setStatus(product.getStatus());
        vo.setAuditStatus(product.getAuditStatus());
        vo.setAuditRemark(product.getAuditRemark());
        vo.setAuditAt(product.getAuditAt());
        vo.setOwnerId(product.getOwnerId());
        vo.setCreatedAt(product.getCreatedAt());
        if (owner != null) {
            vo.setSellerName(owner.getUsername());
            vo.setSellerPhone(owner.getPhone());
        }
        return vo;
    }
}

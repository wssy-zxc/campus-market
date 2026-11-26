package com.campus.market.service;

import com.campus.market.common.CurrentUser;
import com.campus.market.common.PageResult;
import com.campus.market.dto.request.ProductAuditRequest;
import com.campus.market.dto.response.ProductAdminVO;
import com.campus.market.entity.Product;
import org.springframework.web.multipart.MultipartFile;

/** 商品。分为「前台只读」和「后台管理」两组能力。 */
public interface ProductService {

    // ---- 前台 ----

    /**
     * 前台商品列表。只返回「已上架 且 审核已通过」的商品——
     * 卖家提交后要等管理员审，买家不能先看到。
     */
    PageResult<Product> listProducts(String keyword, String category, int page, int size);

    Product getProductById(Long id);

    // ---- 后台管理（卖家 / 管理员）----

    /**
     * 后台商品列表，包含已下架、待审核的商品。
     * 管理员看全部；卖家只看自己名下的商品（owner_id = 自己）。
     *
     * @param auditStatus 审核状态筛选，可为空。管理员的「商品审核」页传 0（待审核）
     */
    PageResult<ProductAdminVO> listManageProducts(CurrentUser operator, String keyword, String category,
                                                   Integer status, Integer auditStatus, int page, int size);

    Product createProduct(CurrentUser operator, Product product);

    /** 后台取单个商品用于编辑。卖家只能取自己名下的，管理员不受限。 */
    Product getManageProduct(CurrentUser operator, Long id);

    Product updateProduct(CurrentUser operator, Long id, Product product);

    void deleteProduct(CurrentUser operator, Long id);

    void updateStatus(CurrentUser operator, Long id, Integer status);

    /**
     * 商品审核：通过(1) / 驳回(2)。只有管理员能做。
     * 通过后买家才看得到；驳回要写原因，卖家在商品管理里能看到。
     */
    ProductAdminVO auditProduct(CurrentUser operator, Long id, ProductAuditRequest request);

    /** 上传商品图片，返回可直接访问的 /uploads/xxx 路径。 */
    String uploadImage(MultipartFile file);
}

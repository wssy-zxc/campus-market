package com.campus.market.controller;

import com.campus.market.common.CurrentUser;
import com.campus.market.common.PageResult;
import com.campus.market.common.Result;
import com.campus.market.dto.request.ProductAuditRequest;
import com.campus.market.dto.response.ProductAdminVO;
import com.campus.market.entity.Product;
import com.campus.market.service.ProductService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    // ---- 前台，不需要登录 ----

    @GetMapping("/products")
    public Result<PageResult<Product>> listProducts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(productService.listProducts(keyword, category, page, size));
    }

    @GetMapping("/products/{id}")
    public Result<Product> getProduct(@PathVariable Long id) {
        return Result.success(productService.getProductById(id));
    }

    // ---- 后台，需要学生或管理员 ----

    /** 后台闲置列表。学生只看自己发的，管理员看全部；包含已下架和待审核的闲置。 */
    @GetMapping("/admin/products")
    public Result<PageResult<ProductAdminVO>> listManageProducts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer auditStatus,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireManage();
        return Result.success(productService.listManageProducts(
                operator, keyword, category, status, auditStatus, page, size));
    }

    @PostMapping("/admin/products")
    public Result<Product> createProduct(@RequestBody Product product, HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireStudent();
        return Result.success(productService.createProduct(operator, product));
    }

    /** 后台取单件闲置（编辑页用）。学生只能取自己发的。 */
    @GetMapping("/admin/products/{id}")
    public Result<Product> getManageProduct(@PathVariable Long id, HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireManage();
        return Result.success(productService.getManageProduct(operator, id));
    }

    @PutMapping("/admin/products/{id}")
    public Result<Product> updateProduct(@PathVariable Long id,
                                         @RequestBody Product product,
                                         HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireManage();
        return Result.success(productService.updateProduct(operator, id, product));
    }

    @DeleteMapping("/admin/products/{id}")
    public Result<Void> deleteProduct(@PathVariable Long id, HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireManage();
        productService.deleteProduct(operator, id);
        return Result.success();
    }

    @PatchMapping("/admin/products/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id,
                                     @RequestBody Product body,
                                     HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireManage();
        productService.updateStatus(operator, id, body.getStatus());
        return Result.success();
    }

    @PostMapping("/admin/upload")
    public Result<String> uploadImage(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        CurrentUser.from(request).requireManage();
        return Result.success(productService.uploadImage(file));
    }

    /**
     * 闲置审核：通过(1) / 驳回(2)。只有管理员能做——
     * 学生自己审自己的闲置等于没审。通过后买家才看得到。
     */
    @PutMapping("/admin/products/{id}/audit")
    public Result<ProductAdminVO> auditProduct(@PathVariable Long id,
                                               @Valid @RequestBody ProductAuditRequest body,
                                               HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireAdmin();
        return Result.success(productService.auditProduct(operator, id, body));
    }
}

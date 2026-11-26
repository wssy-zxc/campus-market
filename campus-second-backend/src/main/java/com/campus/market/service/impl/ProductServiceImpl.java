package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.campus.market.common.AuditStatus;
import com.campus.market.common.BusinessException;
import com.campus.market.common.CurrentUser;
import com.campus.market.common.PageResult;
import com.campus.market.common.ProductStatus;
import com.campus.market.dto.request.ProductAuditRequest;
import com.campus.market.dto.response.ProductAdminVO;
import com.campus.market.entity.Product;
import com.campus.market.entity.User;
import com.campus.market.mapper.ProductMapper;
import com.campus.market.mapper.UserMapper;
import com.campus.market.service.ProductService;
import com.campus.market.util.UploadPathResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductServiceImpl implements ProductService {

    private final ProductMapper productMapper;
    private final UserMapper userMapper;

    @Value("${upload.path}")
    private String uploadPath;

    /** Keep in sync with CAMPUS_CATEGORIES in the frontend. */
    private static final List<String> CATEGORIES = List.of(
            "教材书籍", "数码电子", "自行车", "宿舍用品", "服饰鞋包", "考研资料", "其他");

    // ================= 前台 =================

    @Override
    public PageResult<Product> listProducts(String keyword, String category, int page, int size) {
        LambdaQueryWrapper<Product> wrapper = baseQuery(keyword, category)
                .eq(Product::getStatus, ProductStatus.ONLINE) // 前台只展示已上架
                .and(w -> w.isNull(Product::getAuditStatus)   // 审核状态：通过或未设置的才对买家可见
                        .or()
                        .eq(Product::getAuditStatus, AuditStatus.APPROVED));

        long total = productMapper.selectCount(wrapper);
        wrapper.orderByDesc(Product::getCreatedAt).last("LIMIT " + offset(page, size) + ", " + size);
        return PageResult.of(productMapper.selectList(wrapper), total, page, size);
    }

    @Override
    public Product getProductById(Long id) {
        Product product = productMapper.selectById(id);
        // 下架 / 待审核 / 被驳回的闲置对外一律「不存在」：详情页能按 id 直接打开，
        // 这里不挡的话，改个 URL 就能看到还没审或已经下架的东西。
        if (product == null || product.getDeletedAt() != null
                || !ProductStatus.isOnline(product.getStatus())
                || !AuditStatus.isApproved(product.getAuditStatus())) {
            throw new BusinessException(BusinessException.CODE_NOT_FOUND, "闲置不存在或已下架");
        }
        return product;
    }

    // ================= 后台管理 =================

    @Override
    public PageResult<ProductAdminVO> listManageProducts(CurrentUser operator, String keyword, String category,
                                                          Integer status, Integer auditStatus,
                                                          int page, int size) {
        LambdaQueryWrapper<Product> wrapper = baseQuery(keyword, category)
                .eq(status != null, Product::getStatus, status)
                .eq(auditStatus != null, Product::getAuditStatus, auditStatus)
                // 学生只看自己挂出的闲置；管理员的 ownerScope 是 null，等于不加这个条件
                .eq(operator.ownerScope() != null, Product::getOwnerId, operator.ownerScope());

        long total = productMapper.selectCount(wrapper);
        // 待审核的排最前，管理员一进「闲置审核」就是能动手的那批
        wrapper.orderByAsc(Product::getAuditStatus)
                .orderByDesc(Product::getCreatedAt)
                .last("LIMIT " + offset(page, size) + ", " + size);

        return PageResult.of(toAdminVOs(productMapper.selectList(wrapper)), total, page, size);
    }

    @Override
    public Product createProduct(CurrentUser operator, Product product) {
        // 发布闲置是学生的事；管理员只做平台管理，不替学生挂闲置
        if (!operator.isStudent()) {
            throw new BusinessException(BusinessException.CODE_FORBIDDEN, "管理员账号不能发布闲置");
        }
        if (product.getName() == null || product.getName().isBlank()) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "闲置名称不能为空");
        }
        if (product.getPrice() == null) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "闲置价格不能为空");
        }

        product.setId(null);
        // 发布闲置的人就是它的主人（owner_id 不允许为空）
        product.setOwnerId(operator.id());
        if (!ProductStatus.isValid(product.getStatus())) {
            product.setStatus(ProductStatus.ONLINE);
        }
        // 二手闲置只有一件：新发的一律是在售状态，卖掉后才变 0
        product.setStock(1);
        // 发布即上架：学生的闲置默认审核通过，前台马上能搜到。
        // 违规的处理放在事后——管理员在「闲置审核」里驳回/下架即可。
        product.setAuditStatus(AuditStatus.APPROVED);
        product.setAuditRemark(null);
        product.setAuditAt(null);

        productMapper.insert(product);
        return product;
    }

    @Override
    public Product getManageProduct(CurrentUser operator, Long id) {
        return loadManageable(operator, id);
    }

    @Override
    public Product updateProduct(CurrentUser operator, Long id, Product product) {
        Product existing = loadManageable(operator, id);
        requireOnSale(existing);

        // 换了主图就把旧图删掉，免得 uploads 目录里堆孤儿文件
        if (!Objects.equals(existing.getImage(), product.getImage())) {
            deleteImageFile(existing.getImage());
        }

        product.setId(id);
        product.setOwnerId(existing.getOwnerId());   // 归属不允许被请求体改写
        // 卖没卖出去不受编辑影响：改个描述不该让已售出的闲置又变成在售
        product.setStock(existing.getStock());

        // 被驳回过的闲置，整改后要重新过一遍审核，否则学生改两个字就能自己把驳回撤销；
        // 正常闲置编辑即生效，免得改个价格还得等管理员点头
        boolean wasRejected = existing.getAuditStatus() != null
                && existing.getAuditStatus() == AuditStatus.REJECTED;
        product.setAuditStatus(wasRejected ? AuditStatus.PENDING : AuditStatus.APPROVED);
        product.setAuditRemark(null);
        product.setAuditAt(wasRejected ? null : LocalDateTime.now());

        productMapper.updateById(product);
        // updateById 跳过 null：驳回原因（以及待审核时清空的审核时间）得用 set() 显式处理
        productMapper.update(null, new LambdaUpdateWrapper<Product>()
                .eq(Product::getId, id)
                .set(Product::getAuditRemark, null)
                .set(wasRejected, Product::getAuditAt, null));
        return productMapper.selectById(id);
    }

    @Override
    public void deleteProduct(CurrentUser operator, Long id) {
        loadManageable(operator, id);
        // 软删除：只打删除时间戳，记录行和图片文件都留着。订单项与评价里存的是
        // 成交那一刻的名称与图片快照，图片一删，历史评价里全是裂图
        productMapper.update(null, new LambdaUpdateWrapper<Product>()
                .eq(Product::getId, id)
                .isNull(Product::getDeletedAt)
                .set(Product::getDeletedAt, LocalDateTime.now()));
    }

    @Override
    public void updateStatus(CurrentUser operator, Long id, Integer status) {
        if (!ProductStatus.isValid(status)) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "状态只能是 0(下架) 或 1(上架)");
        }
        Product product = loadManageable(operator, id);
        // 已售出的闲置库存不会自己回来，重新上架只是给前台塞一条买不了的空壳；
        // 想再卖只有一条路——订单取消或退款，由 restoreStock 把 stock 还原
        if (ProductStatus.isOnline(status) && product.getStock() != null && product.getStock() <= 0) {
            throw new BusinessException(BusinessException.CODE_CONFLICT, "该闲置已售出，无法重新上架");
        }
        product.setStatus(status);
        productMapper.updateById(product);
    }

    @Override
    public ProductAdminVO auditProduct(CurrentUser operator, Long id, ProductAuditRequest request) {
        operator.requireAdmin();

        Integer result = request.getAuditStatus();
        if (result == null || (result != AuditStatus.APPROVED && result != AuditStatus.REJECTED)) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "审核结果只能是通过或驳回");
        }

        Product product = productMapper.selectById(id);
        if (product == null || product.getDeletedAt() != null) {
            throw new BusinessException(BusinessException.CODE_NOT_FOUND, "闲置不存在");
        }

        String remark = request.getRemark() == null ? null : request.getRemark().trim();
        if (result == AuditStatus.REJECTED && (remark == null || remark.isEmpty())) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "驳回要写清楚原因，对方才知道改什么");
        }

        // 用 set() 显式赋值：updateById 跳过 null，通过时那条驳回原因就清不掉了
        productMapper.update(null, new LambdaUpdateWrapper<Product>()
                .eq(Product::getId, id)
                .set(Product::getAuditStatus, result)
                .set(Product::getAuditRemark, remark)
                .set(Product::getAuditAt, LocalDateTime.now()));

        return toAdminVOs(List.of(productMapper.selectById(id))).get(0);
    }

    // ================= 内部工具 =================

    /** 补上发布者用户名和手机号：管理层看闲置列表时得知道这是谁挂出来的。 */
    private List<ProductAdminVO> toAdminVOs(List<Product> products) {
        if (products.isEmpty()) {
            return List.of();
        }
        List<Long> ownerIds = products.stream()
                .map(Product::getOwnerId).filter(Objects::nonNull).distinct().toList();
        Map<Long, User> owners = ownerIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(ownerIds).stream()
                        .collect(Collectors.toMap(User::getId, u -> u));

        List<ProductAdminVO> list = new ArrayList<>(products.size());
        for (Product p : products) {
            list.add(ProductAdminVO.of(p, owners.get(p.getOwnerId())));
        }
        return list;
    }

    /** Shared list filter: not deleted + optional keyword + optional category. */
    private LambdaQueryWrapper<Product> baseQuery(String keyword, String category) {
        String kw = keyword == null ? "" : keyword.trim();
        String cat = category == null ? "" : category.trim();
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<Product>()
                .isNull(Product::getDeletedAt)
                .eq(!cat.isEmpty(), Product::getCategory, cat);

        if (!kw.isEmpty()) {
            String categoryHit = CATEGORIES.stream().filter(c -> c.contains(kw)).findFirst().orElse(null);
            if (kw.length() == 1 && categoryHit != null) {
                // "书" means the book category, not a name fragment like "书桌".
                // Description is still searched so items worded as "单词书" are kept.
                wrapper.and(w -> w.eq(Product::getCategory, categoryHit)
                        .or().like(Product::getDescription, kw));
            } else {
                wrapper.and(w -> w.like(Product::getName, kw)
                        .or().like(Product::getDescription, kw)
                        .or().like(Product::getCategory, kw));
            }
        }
        return wrapper;
    }

    /** 取闲置，并校验当前操作者有没有管理它的权限。 */
    private Product loadManageable(CurrentUser operator, Long id) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BusinessException(BusinessException.CODE_NOT_FOUND, "闲置不存在");
        }
        // 学生只能改自己挂出的闲置；管理员不受限
        if (operator.isStudent() && !Objects.equals(product.getOwnerId(), operator.id())) {
            throw new BusinessException(BusinessException.CODE_FORBIDDEN, "无权操作他人发布的闲置");
        }
        return product;
    }

    /**
     * 已经卖出去的闲置不允许再改。
     *
     * <p>下单时 stock 就置 0（只有取消、退款才会还原成 1），订单项里存的是成交那一刻的
     * 名称与价格快照。这时候再让人改价、改名，详情页和订单就对不上了，纠纷时也没有凭据。
     * 唯一例外是订单取消 / 退款，那条路会把 stock 还原，之后自然就能改。
     */
    private void requireOnSale(Product product) {
        if (product.getStock() != null && product.getStock() <= 0) {
            throw new BusinessException(BusinessException.CODE_CONFLICT, "该闲置已售出，不能再修改");
        }
    }

    private static int offset(int page, int size) {
        return Math.max(0, (page - 1) * size);
    }

    /** 上传目录（绝对路径）。统一走 UploadPathResolver，避免相对路径随启动目录变化。 */
    private File uploadDir() {
        return UploadPathResolver.resolve(uploadPath).toFile();
    }

    /**
     * 规整上传文件名。
     *
     * <p>有的环境下 MultipartFile 的原始文件名会被按 ISO-8859-1 解码成乱码
     * （"充电器.png" 变成 "åçµå¨.png"）。Tomcat 10 / Spring Boot 3 默认已按 UTF-8
     * 解析，此时原样返回即可，不能再转。
     *
     * <p>判断办法：把字符串按 ISO-8859-1 取字节再按 UTF-8 还原。如果原字符串本身
     * 就是正常中文，这一步会把非 ASCII 字符变成 '?'，结果里带 '?' 说明原字符串没问题；
     * 反过来如果原字符串是乱码，这一步正好能还原出正确的中文。
     */
    private String normalizeFilename(String filename) {
        if (filename == null || filename.isEmpty()) {
            return filename;
        }
        try {
            String decoded = new String(filename.getBytes("ISO-8859-1"), "UTF-8");
            if (!decoded.contains("?")) {
                return decoded;
            }
        } catch (UnsupportedEncodingException ignored) {
            // 不会发生：ISO-8859-1 与 UTF-8 都是 JVM 必须支持的标准编码
        }
        return filename;
    }

    private void deleteImageFile(String imagePath) {
        if (imagePath == null || !imagePath.startsWith("/uploads/")) {
            return;
        }
        String filename = normalizeFilename(imagePath.substring("/uploads/".length()));
        File file = new File(uploadDir(), filename);
        if (file.exists() && !file.delete()) {
            log.warn("删除旧图片失败: {}", file.getAbsolutePath());
        }
    }

    @Override
    public String uploadImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("文件为空");
        }
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isEmpty()) {
            throw new BusinessException("文件名不能为空");
        }

        String filename = normalizeFilename(originalFilename);
        File dir = uploadDir();
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BusinessException("无法创建上传目录");
        }
        if (!dir.canWrite()) {
            throw new BusinessException("上传目录没有写入权限");
        }

        File targetFile = new File(dir, filename);
        // 同名不覆盖，追加时间戳另存
        if (targetFile.exists()) {
            filename = withTimestamp(filename);
            targetFile = new File(dir, filename);
        }

        try {
            file.transferTo(targetFile);
        } catch (IOException e) {
            log.error("文件上传失败: {}", targetFile.getAbsolutePath(), e);
            throw new BusinessException("文件上传失败: " + e.getMessage());
        }

        String resultPath = "/uploads/" + filename;
        log.info("图片上传成功: {} ({} 字节)", resultPath, file.getSize());
        return resultPath;
    }

    /** 在扩展名前插入时间戳，例如 a.png -> a_1784298631721.png */
    private String withTimestamp(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0) {
            return filename + "_" + System.currentTimeMillis();
        }
        return filename.substring(0, dot) + "_" + System.currentTimeMillis() + filename.substring(dot);
    }
}

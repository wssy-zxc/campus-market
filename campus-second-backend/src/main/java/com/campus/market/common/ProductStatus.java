package com.campus.market.common;

/**
 * 商品的上下架状态，存 product.status。
 *
 * <p>下架的商品等于暂时不卖：前台列表和详情都看不到，但后台还留着，随时可以再上架。
 * 前端 前端/src/utils/constants.js 里的 PRODUCT_STATUS 要和这里保持一致。
 */
public final class ProductStatus {

    /** 下架：前台不可见 */
    public static final int OFFLINE = 0;

    /** 上架：前台可见（还要过了审核） */
    public static final int ONLINE = 1;

    private ProductStatus() {
    }

    /** null 视为下架：老数据没有值的时候宁可少卖，也别把不该露的露出去。 */
    public static boolean isOnline(Integer status) {
        return status != null && status == ONLINE;
    }

    public static boolean isValid(Integer status) {
        return status != null && (status == ONLINE || status == OFFLINE);
    }
}

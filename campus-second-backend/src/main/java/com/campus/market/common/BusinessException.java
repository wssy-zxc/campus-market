package com.campus.market.common;

import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {
    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public BusinessException(String message) {
        this(10000, message);
    }

    // 常用错误码
    public static final int CODE_PARAM_ERROR = 10001;
    public static final int CODE_UNAUTHORIZED = 10002;
    public static final int CODE_FORBIDDEN = 10003;
    public static final int CODE_NOT_FOUND = 10004;
    public static final int CODE_STOCK_NOT_ENOUGH = 10010;
    public static final int CODE_ORDER_CANNOT_CANCEL = 10020;
    public static final int CODE_CONFLICT = 10030;
}

package com.campus.market.controller;

import com.campus.market.common.BusinessException;
import com.campus.market.common.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 业务异常统一返回 HTTP 200 + body 里的 code，前端按 code !== 0 处理。
     *
     * <p>唯一例外是「未登录」：它要带上真正的 HTTP 401，
     * 否则前端只弹一句提示、登录态却还留着，看起来就是「明明登录了却说没登录」。
     * 前端 request.js 的 401 分支会清掉登录态并跳登录页。
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> handleBusinessException(BusinessException e) {
        Result<Void> body = Result.error(e.getCode(), e.getMessage());
        if (e.getCode() == BusinessException.CODE_UNAUTHORIZED) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
        }
        return ResponseEntity.ok(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidationException(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .findFirst()
                .orElse("参数校验失败");
        return Result.error(BusinessException.CODE_PARAM_ERROR, message);
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        if (e instanceof org.springframework.web.servlet.resource.NoResourceFoundException) {
            log.warn("静态资源未找到: {}", e.getMessage());
            return Result.error(404, "资源不存在");
        }
        log.error("系统异常: {}", e.getMessage(), e);
        return Result.error("系统内部错误: " + e.getMessage());
    }
}

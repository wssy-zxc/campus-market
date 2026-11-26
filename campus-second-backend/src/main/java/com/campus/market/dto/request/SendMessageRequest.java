package com.campus.market.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 发送聊天消息的请求体。 */
@Data
public class SendMessageRequest {
    @NotBlank(message = "消息内容不能为空")
    private String content;
}

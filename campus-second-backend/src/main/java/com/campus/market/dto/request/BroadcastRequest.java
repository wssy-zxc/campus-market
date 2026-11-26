package com.campus.market.dto.request;

import com.campus.market.common.NotificationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 管理员发站内通知。不指定 userId 就发给全体学生。 */
@Data
public class BroadcastRequest {

    /** 见 NotificationType：2-系统消息。订单通知是系统自己发的，不能手填。 */
    private Integer type = NotificationType.SYSTEM;

    @NotBlank(message = "标题不能为空")
    @Size(max = 100, message = "标题最多100个字符")
    private String title;

    @NotBlank(message = "内容不能为空")
    @Size(max = 500, message = "内容最多500个字符")
    private String content;

    /** 可选的站内跳转路径，比如 /orders */
    @Size(max = 255, message = "跳转路径最多255个字符")
    private String link;

    /** 只发给某个人；为空表示全体学生 */
    private Long userId;
}

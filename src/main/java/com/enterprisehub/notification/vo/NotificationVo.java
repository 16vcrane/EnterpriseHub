package com.enterprisehub.notification.vo;

import com.enterprisehub.notification.domain.NotificationStatus;
import java.time.LocalDateTime;

public record NotificationVo(
        Long id,
        String channel,
        String title,
        String content,
        String businessType,
        Long businessId,
        NotificationStatus status,
        LocalDateTime sentAt,
        LocalDateTime readAt,
        LocalDateTime createdAt
) {
}

package org.allright.servernotification.notification.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record UnreadCountResponse(
        @Schema(description = "읽지 않은 인앱 알림 수", example = "3")
        long unreadCount
) {
}

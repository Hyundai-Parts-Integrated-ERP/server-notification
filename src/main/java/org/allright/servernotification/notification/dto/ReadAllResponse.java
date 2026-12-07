package org.allright.servernotification.notification.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record ReadAllResponse(
        @Schema(description = "새로 읽음 처리한 알림 수", example = "3")
        int updatedCount
) {
}

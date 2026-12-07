package org.allright.servernotification.notification.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record PublishNotificationResponse(
        @Schema(example = "[3301, 3302]")
        List<Long> notificationIds,
        @Schema(example = "2")
        int recipientCount
) {}

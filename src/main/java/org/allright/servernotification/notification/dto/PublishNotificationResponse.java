package org.allright.servernotification.notification.dto;

import java.util.List;

public record PublishNotificationResponse(
        List<Long> notificationIds,
        int recipientCount
) {}

package org.allright.servernotification.notification.dto;

import org.allright.servernotification.notification.domain.Notification;
import org.allright.servernotification.notification.domain.NotificationChannel;
import org.allright.servernotification.notification.domain.NotificationSourceType;
import org.allright.servernotification.notification.domain.NotificationType;
import org.springframework.data.domain.Page;

import java.time.OffsetDateTime;
import java.util.List;

public record GetAdminNotificationResponse(
        List<Content> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public static GetAdminNotificationResponse from(Page<Notification> notifications) {
        Page<Content> result = notifications.map(Content::from);
        return new GetAdminNotificationResponse(
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    public record Content(
            Long id,
            String recipient,
            NotificationType type,
            String title,
            String body,
            NotificationSourceType sourceType,
            String sourceNo,
            List<NotificationChannel> channels,
            boolean read,
            OffsetDateTime readAt,
            OffsetDateTime createdAt
    ) {
        private static Content from(Notification notification) {
            var item = GetNotificationResponse.Content.from(notification);
            return new Content(
                    item.id(),
                    notification.getRecipientEmployeeNumber(),
                    item.type(),
                    item.title(),
                    item.body(),
                    item.sourceType(),
                    item.sourceNo(),
                    item.channels(),
                    item.read(),
                    item.readAt(),
                    item.createdAt()
            );
        }
    }
}

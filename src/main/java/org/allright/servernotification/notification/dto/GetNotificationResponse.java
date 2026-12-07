package org.allright.servernotification.notification.dto;

import org.allright.servernotification.notification.domain.Notification;
import org.allright.servernotification.notification.domain.NotificationChannel;
import org.allright.servernotification.notification.domain.NotificationSourceType;
import org.allright.servernotification.notification.domain.NotificationType;
import org.springframework.data.domain.Page;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

public record GetNotificationResponse(
        List<Content> content,
        int page,
        int size,
        long totalElements,
        int totalPages
        ) {
    public static GetNotificationResponse from(Page<Notification> page) {
        return new GetNotificationResponse(
                page.getContent().stream()
                        .map(Content::from)
                        .toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }

    public record Content(
            Long id,
            NotificationType type,
            String title,
            String body,
            NotificationSourceType sourceType,
            String sourceNo,
            Long sourceId,
            List<NotificationChannel> channels,
            boolean read,
            OffsetDateTime readAt,
            OffsetDateTime createdAt
    ) {

        public static Content from(Notification notification) {
            return new Content(
                    notification.getId(),
                    notification.getType(),
                    notification.getTitle(),
                    notification.getBody(),
                    notification.getSourceType(),
                    notification.getSourceNo(),
                    notification.getSourceId(),
                    notification.getChannels().stream().sorted().toList(),
                    notification.isRead(),
                    notification.getReadAt(),
                    notification.getCreatedAt()
            );
        }
    }
}

package org.allright.servernotification.notification.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.allright.servernotification.notification.domain.Notification;
import org.allright.servernotification.notification.domain.NotificationChannel;
import org.allright.servernotification.notification.domain.NotificationSourceType;
import org.allright.servernotification.notification.domain.NotificationType;
import org.springframework.data.domain.Page;

import java.time.OffsetDateTime;
import java.util.List;

public record GetAdminNotificationResponse(
        List<Content> content,
        @Schema(description = "0부터 시작하는 현재 페이지 번호", example = "0")
        int page,
        @Schema(description = "페이지당 최대 알림 수", example = "20")
        int size,
        @Schema(description = "조회 조건에 일치하는 전체 알림 수", example = "1")
        long totalElements,
        @Schema(description = "조회 조건에 일치하는 전체 페이지 수", example = "1")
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

    @Schema(name = "AdminNotificationItem", description = "관리자 조회용 알림")
    public record Content(
            Long id,
            @Schema(description = "수신자 사번", example = "BR002")
            String recipient,
            NotificationType type,
            String title,
            String body,
            NotificationSourceType sourceType,
            @Schema(description = "출처 업무 번호. 이전 알림에는 없을 수 있습니다.",
                    types = {"string", "null"}, example = "SO-2026-0012")
            String sourceNo,
            List<NotificationChannel> channels,
            @Schema(description = "읽은 시각이 기록되어 있으면 true")
            boolean read,
            @Schema(description = "최초 읽은 시각. 미읽음이면 null입니다.",
                    types = {"string", "null"}, format = "date-time", example = "2026-11-25T10:05:00+09:00")
            OffsetDateTime readAt,
            @Schema(description = "알림 생성 시각", example = "2026-11-25T10:00:00+09:00")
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

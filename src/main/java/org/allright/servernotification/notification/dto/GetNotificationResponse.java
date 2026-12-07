package org.allright.servernotification.notification.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.allright.servernotification.notification.domain.Notification;
import org.allright.servernotification.notification.domain.NotificationChannel;
import org.allright.servernotification.notification.domain.NotificationSourceType;
import org.allright.servernotification.notification.domain.NotificationType;
import org.springframework.data.domain.Page;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

public record GetNotificationResponse(
        List<Content> content,
        @Schema(description = "0부터 시작하는 현재 페이지 번호", example = "0")
        int page,
        @Schema(example = "20")
        int size,
        @Schema(example = "1")
        long totalElements,
        @Schema(example = "1")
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

    @Schema(name = "NotificationItem", description = "수신자별 알림")
    public record Content(
            @Schema(example = "3301")
            Long id,
            @Schema(example = "SO_SHIPPED")
            NotificationType type,
            @Schema(example = "발주 출고")
            String title,
            @Schema(example = "SO-2026-0012가 출고되었습니다.")
            String body,
            @Schema(example = "SALES_ORDER")
            NotificationSourceType sourceType,
            @Schema(description = "출처 업무 번호. 이전 알림에는 없을 수 있습니다.", types = {"string", "null"}, example = "SO-2026-0012")
            String sourceNo,
            @Schema(description = "이전 알림의 숫자 참조 ID. sourceNo가 없을 때 사용합니다.", types = {"integer", "null"}, example = "null")
            Long sourceId,
            @Schema(example = "[\"INAPP\", \"PUSH\"]")
            List<NotificationChannel> channels,
            @Schema(description = "readAt이 있으면 true", example = "true")
            boolean read,
            @Schema(
                    description = "최초 읽은 시각. 미읽음이면 null입니다.",
                    types = {"string", "null"},
                    example = "2026-11-25T10:05:00+09:00"
            )
            OffsetDateTime readAt,
            @Schema(example = "2026-11-25T10:00:00+09:00")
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
                    toKst(notification.getReadAt()),
                    toKst(notification.getCreatedAt())
            );
        }

        private static OffsetDateTime toKst(OffsetDateTime dateTime) {
            return dateTime == null
                    ? null
                    : dateTime.withOffsetSameInstant(ZoneOffset.ofHours(9));
        }
    }
}

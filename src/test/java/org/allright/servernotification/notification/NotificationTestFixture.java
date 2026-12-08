package org.allright.servernotification.notification;

import org.allright.servernotification.notification.domain.Notification;
import org.allright.servernotification.notification.domain.NotificationChannel;
import org.allright.servernotification.notification.domain.NotificationSourceType;
import org.allright.servernotification.notification.domain.NotificationType;

import java.time.OffsetDateTime;
import java.util.List;

final class NotificationTestFixture {

    private NotificationTestFixture() {
    }

    static Notification notification(String employeeNumber, NotificationChannel... channels) {
        return notification(employeeNumber, OffsetDateTime.parse("2026-11-25T10:00:00+09:00"), channels);
    }

    static Notification notification(String employeeNumber, OffsetDateTime createdAt, NotificationChannel... channels) {
        return Notification.builder()
                .recipientEmployeeNumber(employeeNumber)
                .type(NotificationType.SO_SHIPPED)
                .title("발주 출고")
                .body("SO-2026-0012가 출고되었습니다.")
                .sourceType(NotificationSourceType.SO)
                .sourceNo("SO-2026-0012")
                .channels(List.of(channels))
                .createdAt(createdAt)
                .build();
    }
}

package org.allright.servernotification.notification.service;

import lombok.RequiredArgsConstructor;
import org.allright.servernotification.notification.domain.Notification;
import org.allright.servernotification.notification.dto.PublishNotificationRequest;
import org.allright.servernotification.notification.dto.PublishNotificationResponse;
import org.allright.servernotification.notification.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final Clock clock;

    @Transactional
    public PublishNotificationResponse publish(
            PublishNotificationRequest request,
            List<String> employeeNumbers
    ) {
        OffsetDateTime now = OffsetDateTime.now(clock);

        List<Notification> notifications = employeeNumbers.stream()
                .distinct()
                .map(employeeNumber -> Notification.builder()
                        .recipientEmployeeNumber(employeeNumber)
                        .type(request.type())
                        .title(request.title())
                        .body(request.body())
                        .sourceType(request.sourceType())
                        .sourceNo(request.sourceNo())
                        .channels(request.channels())
                        .createdAt(now)
                        .build())
                .toList();

        List<Long> notificationIds = notificationRepository.saveAll(notifications)
                .stream()
                .map(Notification::getId)
                .toList();

        return new PublishNotificationResponse(
                notificationIds,
                notificationIds.size()
        );
    }


}

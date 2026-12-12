package org.allright.servernotification.notification.service;

import lombok.RequiredArgsConstructor;
import org.allright.servernotification.global.exception.BusinessException;
import org.allright.servernotification.notification.domain.Notification;
import org.allright.servernotification.notification.domain.NotificationChannel;
import org.allright.servernotification.notification.dto.*;
import org.allright.servernotification.notification.exception.NotificationErrorCode;
import org.allright.servernotification.notification.repository.NotificationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final RecipientResolver recipientResolver;
    private final Clock clock;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PublishNotificationResponse publish(
            PublishNotificationRequest request,
            String userId,
            String traceId
    ) {
        String eventId = request.eventId();

        if (eventId != null && notificationRepository.registerPublication(eventId) == 0) {
            List<Long> ids = notificationRepository.findPublishedIds(eventId);
            return new PublishNotificationResponse(ids, ids.size());
        }

        List<String> employeeNumbers = recipientResolver.resolve(
                request.recipients(), userId, traceId
        );

        OffsetDateTime now = OffsetDateTime.now(clock);

        List<Notification> notifications = employeeNumbers.stream()
                .distinct()
                .map(employeeNumber -> Notification.builder()
                        .recipientEmployeeNumber(employeeNumber)
                        .eventId(eventId)
                        .type(request.type())
                        .priority(request.priority())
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

    @Transactional(readOnly = true)
    public GetNotificationResponse getNotifications(
            String employeeNumber,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(page, size);

        Page<Notification> notifications =
                notificationRepository.findMyNotifications(
                        employeeNumber,
                        NotificationChannel.IN_APP,
                        pageable
                );

        return GetNotificationResponse.from(notifications);
    }

    @Transactional(readOnly = true)
    public UnreadCountResponse getUnreadCount(String employeeNumber) {
        long count = notificationRepository.countUnreadNotification(
                employeeNumber,
                NotificationChannel.IN_APP
        );

        return new UnreadCountResponse(count);
    }

    @Transactional
    public GetNotificationResponse.Content markAsRead(String employeeNumber, Long id) {
        Notification notification = notificationRepository.findByIdAndRecipientEmployeeNumber(id, employeeNumber)
                .orElseThrow(() -> new BusinessException(NotificationErrorCode.NOTIFICATION_ERROR_CODE));

        notification.markAsRead(OffsetDateTime.now(clock));
        return GetNotificationResponse.Content.from(notification);
    }

    @Transactional
    public ReadAllResponse markAllAsRead(String employeeNumber) {
        int updatedCount = notificationRepository.markAllAsRead(
                employeeNumber, NotificationChannel.IN_APP, OffsetDateTime.now(clock)
        );
        return new ReadAllResponse(updatedCount);
    }

    @Transactional(readOnly = true)
    public GetAdminNotificationResponse getAdminNotification(
            String recipient,
            OffsetDateTime from,
            OffsetDateTime to,
            int page,
            int size
    ) {
        AdminNotificationPeriod period = AdminNotificationPeriod.of(from, to, clock);

        Pageable pageable = PageRequest.of(
                page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id")
        );

        Specification<Notification> filters = (root, query, builder) -> {
            var createdAt = root.<OffsetDateTime>get("createdAt");
            var withinPeriod = builder.and(
                    builder.greaterThanOrEqualTo(createdAt, period.start()),
                    builder.lessThan(createdAt, period.end())
            );

            if (!StringUtils.hasText(recipient)) {
                return withinPeriod;
            }
            return builder.and(
                    withinPeriod, builder.equal(root.get("recipientEmployeeNumber"), recipient)
            );
        };

        return GetAdminNotificationResponse.from(
                notificationRepository.findAll(filters, pageable)
        );
    }
}

package org.allright.servernotification.notification.service;

import lombok.RequiredArgsConstructor;
import org.allright.servernotification.global.exception.BusinessException;
import org.allright.servernotification.global.exception.CommonErrorCode;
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
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private static final Duration MAX_ADMIN_PERIOD = Duration.ofDays(31);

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
        OffsetDateTime end;
        if (to != null) {
            end = to;
        } else if (from != null) {
            end = from.plus(MAX_ADMIN_PERIOD);
        } else {
            end = OffsetDateTime.now(clock);
        }

        OffsetDateTime start = from != null ? from : end.minus(MAX_ADMIN_PERIOD);

        if (!start.isBefore(end)) {
            throw new BusinessException(CommonErrorCode.VALIDATION_FAILED);
        }
        if (Duration.between(start, end).compareTo(MAX_ADMIN_PERIOD) > 0) {
            throw new BusinessException(NotificationErrorCode.PERIOD_TOO_LONG);
        }

        Pageable pageable = PageRequest.of(
                page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id")
        );

        Specification<Notification> filters = (root, query, builder) -> {
            var createdAt = root.<OffsetDateTime>get("createdAt");
            var period = builder.and(
                    builder.greaterThanOrEqualTo(createdAt, start),
                    builder.lessThan(createdAt, end)
            );

            if (recipient == null) {
                return period;
            }
            return builder.and(
                    period, builder.equal(root.get("recipientEmployeeNumber"), recipient)
            );
        };

        return GetAdminNotificationResponse.from(
                notificationRepository.findAll(filters, pageable)
        );
    }
}

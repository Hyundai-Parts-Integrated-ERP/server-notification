package org.allright.servernotification.notification.service;

import org.allright.servernotification.global.exception.BusinessException;
import org.allright.servernotification.global.exception.CommonErrorCode;
import org.allright.servernotification.notification.exception.NotificationErrorCode;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;

record AdminNotificationPeriod(OffsetDateTime start, OffsetDateTime end) {
    private static final Duration MAX_PERIOD = Duration.ofDays(31);

    AdminNotificationPeriod {
        if (!start.isBefore(end)) {
            throw new BusinessException(CommonErrorCode.VALIDATION_FAILED);
        }
        if (Duration.between(start, end).compareTo(MAX_PERIOD) > 0) {
            throw new BusinessException(NotificationErrorCode.PERIOD_TOO_LONG);
        }
    }

    static AdminNotificationPeriod of(OffsetDateTime from, OffsetDateTime to, Clock clock) {
        OffsetDateTime end = to;
        if (end == null) {
            end = from == null ? OffsetDateTime.now(clock) : from.plus(MAX_PERIOD);
        }
        OffsetDateTime start = from == null ? end.minus(MAX_PERIOD) : from;
        return new AdminNotificationPeriod(start, end);
    }
}

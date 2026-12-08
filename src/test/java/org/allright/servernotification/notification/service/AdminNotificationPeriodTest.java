package org.allright.servernotification.notification.service;

import org.allright.servernotification.global.exception.BusinessException;
import org.allright.servernotification.global.exception.CommonErrorCode;
import org.allright.servernotification.notification.exception.NotificationErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class AdminNotificationPeriodTest {
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-12-08T12:00:00+09:00");
    private static final Clock CLOCK = Clock.fixed(NOW.toInstant(), NOW.getOffset());
    private static final OffsetDateTime FROM = OffsetDateTime.parse("2026-11-01T00:00:00+09:00");

    @Test
    void usesLast31DaysWhenBothDatesAreOmitted() {
        var period = AdminNotificationPeriod.of(null, null, CLOCK);

        assertThat(period.start()).isEqualTo(NOW.minusDays(31));
        assertThat(period.end()).isEqualTo(NOW);
    }

    @Test
    void uses31DaysAfterFromWhenToIsOmitted() {
        var period = AdminNotificationPeriod.of(FROM, null, CLOCK);

        assertThat(period.start()).isEqualTo(FROM);
        assertThat(period.end()).isEqualTo(FROM.plusDays(31));
    }

    @Test
    void uses31DaysBeforeToWhenFromIsOmitted() {
        var period = AdminNotificationPeriod.of(null, FROM, CLOCK);

        assertThat(period.start()).isEqualTo(FROM.minusDays(31));
        assertThat(period.end()).isEqualTo(FROM);
    }

    @Test
    void acceptsExactly31DaysAcrossDifferentOffsets() {
        var to = FROM.plusDays(31).withOffsetSameInstant(ZoneOffset.UTC);
        var period = AdminNotificationPeriod.of(FROM, to, CLOCK);

        assertThat(period.start()).isEqualTo(FROM);
        assertThat(period.end()).isEqualTo(to);
    }

    @Test
    void rejectsPeriodsLongerThan31Days() {
        var to = FROM.plusDays(31).plusNanos(1);

        assertThatExceptionOfType(BusinessException.class)
                .isThrownBy(() -> AdminNotificationPeriod.of(FROM, to, CLOCK))
                .satisfies(exception -> assertThat(exception.getErrorCode()).isEqualTo(NotificationErrorCode.PERIOD_TOO_LONG));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-11-01T00:00:00+09:00", "2026-10-31T15:00:00Z", "2026-10-31T23:59:59+09:00"})
    void rejectsToAtOrBeforeFrom(String to) {
        assertThatExceptionOfType(BusinessException.class)
                .isThrownBy(() -> AdminNotificationPeriod.of(FROM, OffsetDateTime.parse(to), CLOCK))
                .satisfies(exception -> assertThat(exception.getErrorCode()).isEqualTo(CommonErrorCode.VALIDATION_FAILED));
    }
}

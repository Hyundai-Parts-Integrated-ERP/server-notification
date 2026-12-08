package org.allright.servernotification.notification;

import org.allright.servernotification.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

import static org.allright.servernotification.global.auth.AuthHeaders.ROLE;
import static org.allright.servernotification.notification.NotificationTestFixture.notification;
import static org.allright.servernotification.notification.domain.NotificationChannel.IN_APP;
import static org.allright.servernotification.notification.domain.NotificationChannel.PUSH;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminNotificationQueryTest {
    private static final String BASE = "/api/v1/notification/admin/notifications";
    private static final String RECIPIENT = "ADMIN001";
    private static final String OTHER_RECIPIENT = "ADMIN002";
    private static final String FROM = "2026-11-25T00:00:00+09:00";
    private static final String TO = "2026-11-26T00:00:00+09:00";
    private static final OffsetDateTime START = OffsetDateTime.parse(FROM);
    private static final OffsetDateTime END = OffsetDateTime.parse(TO);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private NotificationRepository repository;

    @Test
    void bindsOffsetDateTimesAndFiltersByRecipientWithinHalfOpenPeriod() throws Exception {
        Long atStart = repository.save(notification(RECIPIENT, START, IN_APP)).getId();
        repository.save(notification(RECIPIENT, START.minusSeconds(1), IN_APP));
        repository.save(notification(RECIPIENT, END, IN_APP));
        repository.save(notification(OTHER_RECIPIENT, START.plusSeconds(1), IN_APP));

        mvc.perform(get(BASE).header(ROLE, "ADMIN")
                        .param("from", FROM).param("to", TO).param("recipient", RECIPIENT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(atStart));
    }

    @ParameterizedTest
    @EmptySource
    @ValueSource(strings = {"   "})
    void blankRecipientReturnsAllRecipientsInDescendingOrder(String recipient) throws Exception {
        repository.save(notification(RECIPIENT, START, IN_APP));
        Long atLaterTime = repository.save(notification(RECIPIENT, START.plusHours(1), IN_APP)).getId();
        Long atSameTime = repository.save(notification(OTHER_RECIPIENT, START.plusHours(1), PUSH)).getId();
        repository.save(notification(OTHER_RECIPIENT, START.plusMinutes(1), PUSH));

        mvc.perform(get(BASE).header(ROLE, "ADMIN")
                        .param("from", FROM).param("to", TO).param("recipient", recipient).param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(atSameTime))
                .andExpect(jsonPath("$.content[1].id").value(atLaterTime));
    }
}

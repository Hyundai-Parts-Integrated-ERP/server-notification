package org.allright.servernotification.notification;

import jakarta.persistence.EntityManager;
import org.allright.servernotification.notification.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.allright.servernotification.global.auth.AuthHeaders.EMPLOYEE_NUMBER;
import static org.allright.servernotification.notification.NotificationTestFixture.notification;
import static org.allright.servernotification.notification.domain.NotificationChannel.IN_APP;
import static org.allright.servernotification.notification.domain.NotificationChannel.PUSH;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class NotificationReadTest {

    private static final String BASE = "/api/v1/notification/notifications";
    private static final String OWNER = "READ001";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private NotificationRepository repository;

    @Autowired
    private EntityManager entityManager;

    @MockitoBean
    private Clock clock;

    @BeforeEach
    void setClock() {
        when(clock.getZone()).thenReturn(ZoneId.of("Asia/Seoul"));
        when(clock.instant()).thenReturn(Instant.parse("2026-11-25T01:05:00.123456Z"));
    }

    @Test
    void preservesFirstReadTimeInRepeatedRequestsAndList() throws Exception {
        Long id = repository.save(notification(OWNER, IN_APP)).getId();
        String firstReadAt = "2026-11-25T10:05:00.123456+09:00";

        mvc.perform(patch(BASE + "/{id}/read", id).header(EMPLOYEE_NUMBER, OWNER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.read").value(true))
                .andExpect(jsonPath("$.readAt").value(firstReadAt));

        entityManager.flush();
        entityManager.clear();
        when(clock.instant()).thenReturn(Instant.parse("2026-11-25T02:00:00Z"));

        mvc.perform(patch(BASE + "/{id}/read", id).header(EMPLOYEE_NUMBER, OWNER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readAt").value(firstReadAt));

        entityManager.flush();
        entityManager.clear();
        mvc.perform(get(BASE).header(EMPLOYEE_NUMBER, OWNER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id))
                .andExpect(jsonPath("$.content[0].read").value(true))
                .andExpect(jsonPath("$.content[0].readAt").value(firstReadAt))
                .andExpect(jsonPath("$.content[0].createdAt").value("2026-11-25T10:00:00+09:00"));
    }

    @Test
    void returnsNotFoundForMissingNotification() throws Exception {
        mvc.perform(patch(BASE + "/{id}/read", -1L).header(EMPLOYEE_NUMBER, OWNER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOTIFICATION_NOT_FOUND"));
    }

    @Test
    void hidesOtherRecipientsNotificationAndLeavesItUnread() throws Exception {
        Long id = repository.saveAndFlush(notification("READ002", IN_APP)).getId();

        mvc.perform(patch(BASE + "/{id}/read", id).header(EMPLOYEE_NUMBER, OWNER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOTIFICATION_NOT_FOUND"));

        entityManager.flush();
        entityManager.clear();
        assertThat(repository.findById(id).orElseThrow().getReadAt()).isNull();
    }

    @Test
    void readAllReturnsOnlyNewlyReadCountAndClearsUnreadBadge() throws Exception {
        repository.save(notification(OWNER, IN_APP));
        repository.save(notification(OWNER, IN_APP, PUSH));
        repository.save(notification(OWNER, PUSH));
        repository.save(notification("READ002", IN_APP));

        mvc.perform(patch(BASE + "/read-all").header(EMPLOYEE_NUMBER, OWNER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedCount").value(2));
        mvc.perform(patch(BASE + "/read-all").header(EMPLOYEE_NUMBER, OWNER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedCount").value(0));
        mvc.perform(get(BASE + "/unread-count").header(EMPLOYEE_NUMBER, OWNER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));
    }
}

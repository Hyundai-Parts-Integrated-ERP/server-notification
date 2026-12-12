package org.allright.servernotification.notification;

import jakarta.persistence.EntityManager;
import jakarta.validation.Validator;
import org.allright.servernotification.notification.domain.Notification;
import org.allright.servernotification.notification.domain.NotificationChannel;
import org.allright.servernotification.notification.domain.NotificationSourceType;
import org.allright.servernotification.notification.dto.PublishNotificationRequest;
import org.allright.servernotification.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.OffsetDateTime;

import static org.allright.servernotification.notification.NotificationTestFixture.notification;
import static org.allright.servernotification.notification.domain.NotificationChannel.EMAIL;
import static org.allright.servernotification.notification.domain.NotificationChannel.IN_APP;
import static org.allright.servernotification.notification.domain.NotificationChannel.PUSH;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class NotificationPersistenceTest {

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private Validator validator;

    @Autowired
    private NotificationRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void storesRequestedChannelsOncePerNotification() {
        var request = mapper.readValue("""
                {
                  "type": "SO_SHIPPED",
                  "recipients": {
                    "roles": ["BRANCH_MANAGER", "BRANCH_STAFF"],
                    "tenancyCode": "WH-BR-001",
                    "employeeNumbers": []
                  },
                  "title": "발주 출고",
                  "body": "SO-2026-0012가 출고되었습니다.",
                  "sourceType": "SALES_ORDER",
                  "sourceNo": "SO-2026-0012",
                  "channels": ["INAPP", "PUSH", "INAPP"]
                }
                """, PublishNotificationRequest.class);
        assertThat(validator.validate(request)).isEmpty();

        var notification = Notification.builder()
                .recipientEmployeeNumber("100001")
                .type(request.type())
                .title(request.title())
                .body(request.body())
                .sourceType(request.sourceType())
                .sourceNo(request.sourceNo())
                .channels(request.channels())
                .createdAt(OffsetDateTime.parse("2026-12-04T10:00:00+09:00"))
                .build();
        Long id = repository.saveAndFlush(notification).getId();
        entityManager.clear();

        var saved = repository.findById(id).orElseThrow();
        assertThat(saved.getSourceType()).isEqualTo(NotificationSourceType.SO);
        assertThat(saved.getSourceNo()).isEqualTo("SO-2026-0012");
        assertThat(saved.getChannels()).containsExactlyInAnyOrder(NotificationChannel.IN_APP, NotificationChannel.PUSH);
        assertThat(saved.isRead()).isFalse();
    }

    @Test
    void bulkReadUpdatesOnlyUnreadInAppNotificationsOfTheRecipient() {
        String owner = "BULK001";
        OffsetDateTime firstReadAt = OffsetDateTime.parse("2026-11-25T10:05:00+09:00");
        OffsetDateTime bulkReadAt = firstReadAt.plusMinutes(10);

        var inApp = repository.save(notification(owner, IN_APP));
        var mixed = repository.save(notification(owner, IN_APP, PUSH));
        var pushOnly = repository.save(notification(owner, PUSH));
        var emailOnly = repository.save(notification(owner, EMAIL));
        var otherRecipient = repository.save(notification("BULK002", IN_APP));
        var alreadyRead = repository.save(notification(owner, IN_APP));
        alreadyRead.markAsRead(firstReadAt);
        entityManager.flush();
        entityManager.clear();

        int updatedCount = repository.markAllAsRead(owner, IN_APP, bulkReadAt);

        entityManager.clear();
        assertThat(updatedCount).isEqualTo(2);
        assertThat(storedReadAt(inApp).toInstant()).isEqualTo(bulkReadAt.toInstant());
        assertThat(storedReadAt(mixed).toInstant()).isEqualTo(bulkReadAt.toInstant());
        assertThat(storedReadAt(alreadyRead).toInstant()).isEqualTo(firstReadAt.toInstant());
        assertThat(storedReadAt(pushOnly)).isNull();
        assertThat(storedReadAt(emailOnly)).isNull();
        assertThat(storedReadAt(otherRecipient)).isNull();
    }

    private OffsetDateTime storedReadAt(Notification notification) {
        return repository.findById(notification.getId()).orElseThrow().getReadAt();
    }
}

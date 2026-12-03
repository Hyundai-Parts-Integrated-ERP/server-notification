package org.allright.servernotification.notification.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;

import java.time.OffsetDateTime;
import java.util.Objects;

@Entity
@Table(name = "notifications")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 10)
    private String recipientEmployeeNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationType type;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationSourceType sourceType;

    @Column(nullable = false)
    private Long sourceId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationChannel channel;

    private OffsetDateTime readAt;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Builder
    private Notification(
            String recipientEmployeeNumber,
            NotificationType type,
            String title,
            String body,
            NotificationSourceType sourceType,
            Long sourceId,
            NotificationChannel channel,
            OffsetDateTime createdAt
    ) {
        this.recipientEmployeeNumber = recipientEmployeeNumber;
        this.type = type;
        this.title = title;
        this.body = body;
        this.sourceType = sourceType;
        this.sourceId = sourceId;
        this.channel = channel;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public boolean isRead() {
        return readAt != null;
    }

    public void markAsRead(OffsetDateTime readAt) {
        if (!isRead()) {
            this.readAt = Objects.requireNonNull(readAt, "readAt");
        }
    }



}

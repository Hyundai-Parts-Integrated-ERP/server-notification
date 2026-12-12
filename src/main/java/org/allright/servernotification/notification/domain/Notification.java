package org.allright.servernotification.notification.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;

import java.time.OffsetDateTime;
import java.util.*;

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

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationPriority priority;

    @Column(name = "event_id", length = 128, updatable = false)
    private String eventId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationSourceType sourceType;

    // V1 알림의 숫자 참조는 조회용으로 보존한다.
    @Column(name = "source_id", insertable = false, updatable = false)
    private Long sourceId;

    @Column(name = "source_no", columnDefinition = "text")
    private String sourceNo;

    @BatchSize(size = 100)
    @ElementCollection
    @CollectionTable(
            name = "notification_channels",
            joinColumns = @JoinColumn(name = "notification_id")
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false)
    private Set<NotificationChannel> channels;

    private OffsetDateTime readAt;

    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Builder
    private Notification(
            String recipientEmployeeNumber,
            NotificationType type,
            NotificationPriority priority,
            String eventId,
            String title,
            String body,
            NotificationSourceType sourceType,
            String sourceNo,
            Collection<NotificationChannel> channels,
            OffsetDateTime createdAt
    ) {
        this.recipientEmployeeNumber = recipientEmployeeNumber;
        this.type = type;
        this.priority = priority == null ? NotificationPriority.NORMAL : priority;
        this.eventId = eventId;
        this.title = title;
        this.body = body;
        this.sourceType = sourceType;
        this.sourceNo = Objects.requireNonNull(sourceNo, "sourceNo");
        if (channels == null || channels.isEmpty()) {
            throw new IllegalArgumentException("알림 채널을 하나 이상 지정해야 합니다.");
        }
        this.channels = EnumSet.copyOf(channels);
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public Set<NotificationChannel> getChannels() {
        return Collections.unmodifiableSet(channels);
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

package org.allright.servernotification.notification.repository;

import jakarta.persistence.LockModeType;
import org.allright.servernotification.notification.domain.Notification;
import org.allright.servernotification.notification.domain.NotificationChannel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long>, JpaSpecificationExecutor<Notification> {
    @Query("""
                    SELECT n FROM Notification n
                    WHERE n.recipientEmployeeNumber = :employeeNumber
                    AND :channel MEMBER OF n.channels
                    ORDER BY n.createdAt DESC, n.id DESC
            """)
    Page<Notification> findMyNotifications(
            @Param("employeeNumber") String employeeNumber,
            @Param("channel") NotificationChannel channel,
            Pageable pageable
    );

    @Query("""
                    SELECT COUNT(n) FROM Notification n
                    WHERE n.recipientEmployeeNumber = :employeeNumber
                    AND :channel MEMBER OF n.channels
                    AND n.readAt IS NULL
            """)
    long countUnreadNotification(
            @Param("employeeNumber") String employeeNumber,
            @Param("channel") NotificationChannel channel
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Notification> findByIdAndRecipientEmployeeNumber(
            Long id, String employeeNumber
    );


    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
                    UPDATE Notification n
                    SET n.readAt = :readAt
                    WHERE n.recipientEmployeeNumber = :employeeNumber
                    AND n.readAt IS NULL
                    AND :channel MEMBER OF n.channels
            """)
    int markAllAsRead(
            @Param("employeeNumber") String employeeNumber,
            @Param("channel") NotificationChannel channel,
            @Param("readAt") OffsetDateTime readAt
    );

    @Modifying
    @Query(value = """
        INSERT INTO notification_publications (event_id)
        VALUES (:eventId)
        ON CONFLICT (event_id) DO NOTHING
        """, nativeQuery = true)
    int registerPublication(@Param("eventId") String eventId);

    @Query("""
        SELECT n.id FROM Notification n
        WHERE n.eventId = :eventId
        ORDER BY n.id
        """)
    List<Long> findPublishedIds(@Param("eventId") String eventId);

}

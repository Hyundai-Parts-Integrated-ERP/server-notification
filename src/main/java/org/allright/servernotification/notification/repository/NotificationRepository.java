package org.allright.servernotification.notification.repository;

import org.allright.servernotification.notification.domain.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

}

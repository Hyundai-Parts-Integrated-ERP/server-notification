package org.allright.servernotification.notification.controller;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.allright.servernotification.notification.dto.GetNotificationResponse;
import org.allright.servernotification.notification.dto.ReadAllResponse;
import org.allright.servernotification.notification.dto.UnreadCountResponse;
import org.allright.servernotification.notification.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.allright.servernotification.global.auth.AuthHeaders.EMPLOYEE_NUMBER;

@RestController
@RequestMapping("/api/v1/notification/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notificationService;

    @GetMapping
    public ResponseEntity<GetNotificationResponse> getNotifications(
            @RequestHeader(EMPLOYEE_NUMBER) @NotBlank String employeeNumber,
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(
                notificationService.getNotifications(employeeNumber, page, size)
        );
    }

    @GetMapping("/unread-count")
    public ResponseEntity<UnreadCountResponse> getUnreadCount(
            @RequestHeader(EMPLOYEE_NUMBER) @NotBlank String employeeNumber
    ) {
        return ResponseEntity.ok(
                notificationService.getUnreadCount(employeeNumber)
        );
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<GetNotificationResponse.Content> markAsRead(
            @RequestHeader(EMPLOYEE_NUMBER) @NotBlank String employeeNumber,
            @PathVariable("id") Long id
    ) {
        return ResponseEntity.ok(notificationService.markAsRead(employeeNumber, id));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<ReadAllResponse> markAllAsRead(
            @RequestHeader(EMPLOYEE_NUMBER) @NotBlank String employeeNumber
    ) {
        return ResponseEntity.ok(notificationService.markAllAsRead(employeeNumber));
    }


}

package org.allright.servernotification.notification.controller;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.allright.servernotification.global.exception.BusinessException;
import org.allright.servernotification.global.exception.CommonErrorCode;
import org.allright.servernotification.notification.dto.GetAdminNotificationResponse;
import org.allright.servernotification.notification.service.NotificationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;

import static org.allright.servernotification.global.auth.AuthHeaders.ROLE;

@RestController
@RequestMapping("/api/v1/notification/admin/notifications")
@RequiredArgsConstructor
public class AdminNotificationController {
    private final NotificationService notificationService;

    @GetMapping
    public GetAdminNotificationResponse getAdminNotification(
            @RequestHeader(name = ROLE, required = false) String role,
            @RequestParam(name = "recipient", required = false) String recipient,
            @RequestParam(name = "from", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) OffsetDateTime from,
            @RequestParam(name = "to", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) OffsetDateTime to,
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        if (!"ADMIN".equals(role)) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
        return notificationService.getAdminNotification(recipient, from, to, page, size);
    }
}

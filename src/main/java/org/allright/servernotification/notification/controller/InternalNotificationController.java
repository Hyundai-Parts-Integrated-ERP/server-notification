package org.allright.servernotification.notification.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.allright.servernotification.notification.dto.PublishNotificationRequest;
import org.allright.servernotification.notification.dto.PublishNotificationResponse;
import org.allright.servernotification.notification.service.NotificationService;
import org.allright.servernotification.notification.service.RecipientResolver;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/internal/notifications")
@RequiredArgsConstructor
public class InternalNotificationController {
    private final NotificationService notificationService;
    private final RecipientResolver recipientResolver;

    @PostMapping
    public ResponseEntity<PublishNotificationResponse> publish(
            @RequestHeader("X-User-Id") @NotBlank String userId,
            @RequestHeader("X-Trace-Id") @NotBlank String traceId,
            @Valid @RequestBody PublishNotificationRequest request
    ) {
        List<String> employeeNumbers = recipientResolver.resolve(
                request.recipients(),
                userId,
                traceId
        );

        PublishNotificationResponse response = notificationService.publish(request, employeeNumbers);

        return ResponseEntity.accepted().body(response);
    }
}

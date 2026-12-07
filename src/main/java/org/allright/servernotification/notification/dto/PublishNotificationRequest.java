package org.allright.servernotification.notification.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.allright.servernotification.notification.domain.NotificationChannel;
import org.allright.servernotification.notification.domain.NotificationSourceType;
import org.allright.servernotification.notification.domain.NotificationType;

import java.util.List;

public record PublishNotificationRequest(
        @NotNull NotificationType type,
        @NotNull @Valid Recipients recipients,
        @NotBlank @Size(max = 200) String title,
        @NotBlank String body,
        @NotNull NotificationSourceType sourceType,
        @NotBlank String sourceNo,
        @NotEmpty List<@NotNull NotificationChannel> channels
) {
    public record Recipients(
            List<@NotBlank String> roles,
            String branchCode,
            List<@NotBlank @Size(max = 10) String> employeeNumbers
    ) {}
}

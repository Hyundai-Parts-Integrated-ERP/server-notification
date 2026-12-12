package org.allright.servernotification.notification.client;

public record UserResponse(
        String employeeNumber,
        String name,
        String role,
        String tenancyCode,
        String status
) {
}

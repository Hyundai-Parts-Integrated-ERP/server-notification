package org.allright.servernotification.notification.service;

import lombok.RequiredArgsConstructor;
import org.allright.servernotification.global.exception.BusinessException;
import org.allright.servernotification.global.exception.CommonErrorCode;
import org.allright.servernotification.global.exception.ErrorResponse;
import org.allright.servernotification.notification.client.UserClient;
import org.allright.servernotification.notification.client.UserResponse;
import org.allright.servernotification.notification.dto.PublishNotificationRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class RecipientResolver {
    private final UserClient userClient;

    public List<String> resolve(
            PublishNotificationRequest.Recipients recipients,
            String userId,
            String traceId
    ) {
        if (CollectionUtils.isEmpty(recipients.roles()) && CollectionUtils.isEmpty(recipients.employeeNumbers())) {
            throw new BusinessException(CommonErrorCode.VALIDATION_FAILED, List.of(
                    new ErrorResponse.FieldViolation("recipients", "역할이나 사번을 하나 이상 지정해 주세요.")));
        }

        Set<String> employeeNumbers = new LinkedHashSet<>();

        if (recipients.employeeNumbers() != null) {
            employeeNumbers.addAll(recipients.employeeNumbers());
        }

        if (recipients.roles() != null) {
            for (String role : new LinkedHashSet<>(recipients.roles())) {
                List<UserResponse> users = userClient.findUsers(
                        role,
                        recipients.tenancyCode(),
                        userId,
                        traceId
                );

                for (UserResponse user : users) {
                    employeeNumbers.add(user.employeeNumber());
                }
            }
        }

        return List.copyOf(employeeNumbers);
    }
}

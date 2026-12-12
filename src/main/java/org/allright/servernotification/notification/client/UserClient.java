package org.allright.servernotification.notification.client;

import org.allright.servernotification.global.exception.BusinessException;
import org.allright.servernotification.global.exception.CommonErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

@Component
public class UserClient {
    private final RestClient restClient;

    public UserClient(
            RestClient.Builder builder,
            @Value("${services.user.base-url}") String baseUrl,
            @Value("${internal.token}") String internalToken
    ) {
        this.restClient = builder
                .baseUrl(baseUrl)
                .defaultHeader("X-Internal-Token", internalToken)
                .build();
    }

    public List<UserResponse> findUsers(
            String role,
            String tenancyCode,
            String userId,
            String traceId
    ) {
        try {
            List<UserResponse> users = restClient.get()
                    .uri(uriBuilder -> {
                        uriBuilder.path("/internal/users")
                                .queryParam("role", role)
                                .queryParam("status", "ACTIVE");

                        if (StringUtils.hasText(tenancyCode)) {
                            uriBuilder.queryParam("tenancyCode", tenancyCode);
                        }

                        return uriBuilder.build();
                    })
                    .header("X-User-Id", userId)
                    .header("X-Trace-Id", traceId)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<UserResponse>>() {});

            if (users == null || users.stream().anyMatch(UserClient::hasInvalidEmployeeNumber)) {
                throw new BusinessException(CommonErrorCode.UPSTREAM_UNAVAILABLE);
            }

            return users;
        } catch (HttpClientErrorException e) {
            CommonErrorCode errorCode = switch (e.getStatusCode().value()) {
                case 400 -> CommonErrorCode.VALIDATION_FAILED;
                case 401 -> CommonErrorCode.UNAUTHENTICATED;
                case 403 -> CommonErrorCode.FORBIDDEN;
                default -> CommonErrorCode.UPSTREAM_UNAVAILABLE;
            };

            throw new BusinessException(errorCode, e);
        } catch (RestClientException e) {
            throw new BusinessException(CommonErrorCode.UPSTREAM_UNAVAILABLE, e);
        }
    }

    private static boolean hasInvalidEmployeeNumber(UserResponse user) {
        return user == null || !StringUtils.hasText(user.employeeNumber())
                || user.employeeNumber().length() > 10;
    }
}

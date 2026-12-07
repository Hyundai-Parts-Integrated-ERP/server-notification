package org.allright.servernotification.notification.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.allright.servernotification.global.exception.ErrorCode;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum NotificationErrorCode implements ErrorCode {

    NOTIFICATION_ERROR_CODE(HttpStatus.NOT_FOUND, "NOTIFICATION_NOT_FOUND", "알림을 찾을 수 없습니다."),
    PERIOD_TOO_LONG(HttpStatus.BAD_REQUEST, "PERIOD_TOO_LONG", "조회 기간이 최대 허용 기간을 초과했습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}

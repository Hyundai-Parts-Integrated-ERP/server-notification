package org.allright.servernotification.notification.domain;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum NotificationChannel {
    // 앱 내 알림
    @JsonProperty("INAPP")
    IN_APP,
    // 푸시
    PUSH,
    // 이메일
    EMAIL
}

package org.allright.servernotification.notification.domain;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum NotificationSourceType {
    // 구매 발주
    PO,
    // 판매 주문
    @JsonProperty("SALES_ORDER")
    SO,
    // 재고
    STOCK
}

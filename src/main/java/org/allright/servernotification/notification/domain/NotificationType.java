package org.allright.servernotification.notification.domain;

import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;


public enum NotificationType {
    // 구매 발주 승인
    PO_APPROVED,
    // 판매 주문 상품 출고
    SO_SHIPPED,
    // 재고 수량 부족 기준 도달
    STOCK_LOW
}

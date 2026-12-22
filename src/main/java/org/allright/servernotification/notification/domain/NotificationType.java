package org.allright.servernotification.notification.domain;

public enum NotificationType {
    // 구매 발주 승인
    PO_APPROVED,
    PO_RECEIVED,
    // 판매 주문 상품 출고
    SO_SHIPPED,
    // 재고 수량 부족 기준 도달
    STOCK_LOW,
    // 출고
    SO_REQUESTED,
    // 판매 주문 입고 수량 불일치
    SO_RECEIVED_WITH_DISCREPANCY
}

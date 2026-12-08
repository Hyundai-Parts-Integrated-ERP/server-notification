package org.allright.servernotification.notification.dto;

import io.swagger.v3.oas.annotations.media.Schema;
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
        @Schema(example = "SO_SHIPPED")
        @NotNull NotificationType type,
        @NotNull @Valid Recipients recipients,
        @Schema(example = "발주 출고", pattern = "\\S", description = "제목은 1~200자이며 공백만 입력할 수 없습니다.")
        @NotBlank @Size(max = 200) String title,
        @Schema(example = "SO-2026-0012가 출고되었습니다.")
        @NotBlank String body,
        @Schema(example = "SALES_ORDER")
        @NotNull NotificationSourceType sourceType,
        @Schema(description = "출처 문서 또는 재고의 업무 번호", example = "SO-2026-0012")
        @NotBlank String sourceNo,
        @Schema(example = "[\"INAPP\", \"PUSH\"]")
        @NotEmpty List<@NotNull NotificationChannel> channels
) {
    @Schema(description = "roles 또는 employeeNumbers에 하나 이상의 값을 지정해야 합니다.")
    public record Recipients(
            @Schema(description = "활성 사용자를 조회할 역할 목록", example = "[\"BRANCH_MANAGER\", \"BRANCH_STAFF\"]")
            List<@NotBlank String> roles,
            @Schema(description = "역할 조회에만 적용되는 선택 지점 코드", example = "BR-GN01")
            String branchCode,
            @Schema(description = "직접 지정할 수신자 사번 목록 (예: HQ001). 사번은 1~10자이며 공백만 입력할 수 없습니다.", example = "[]")
            List<@NotBlank @Size(max = 10) String> employeeNumbers
    ) {}
}

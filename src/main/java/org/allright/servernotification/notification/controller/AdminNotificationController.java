package org.allright.servernotification.notification.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.allright.servernotification.global.exception.BusinessException;
import org.allright.servernotification.global.exception.CommonErrorCode;
import org.allright.servernotification.global.exception.ErrorResponse;
import org.allright.servernotification.notification.dto.GetAdminNotificationResponse;
import org.allright.servernotification.notification.service.NotificationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;

import static org.allright.servernotification.global.auth.AuthHeaders.ROLE;

@Tag(name = "관리자 알림", description = "관리자용 전체 알림 조회")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/v1/notification/admin/notifications")
@RequiredArgsConstructor
public class AdminNotificationController {
    private final NotificationService notificationService;

    @Operation(summary = "관리자 알림 목록 조회", description = """
            ADMIN만 전체 채널의 알림을 조회할 수 있습니다. 생성 시각이 최신인 순으로 정렬하고,
            생성 시각이 같으면 ID가 큰 순서로 정렬합니다.

            조회 범위는 시작 시각을 포함하고 종료 시각은 제외합니다 (`from <= createdAt < to`).
            조회 기간은 최대 31일입니다. 두 시각을 모두 생략하면 현재 시각 기준 최근 31일을 조회합니다.
            `from`만 지정하면 그 시각부터 31일을, `to`만 지정하면 그 시각 직전 31일을 조회합니다.
            """)
    @ApiResponse(responseCode = "200", description = "알림 목록과 페이지 정보. 결과가 없으면 content는 빈 배열입니다.",
            content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = GetAdminNotificationResponse.class),
                    examples = @ExampleObject(value = """
                            {
                              "content": [
                                {
                                  "id": 3301,
                                  "recipient": "BR002",
                                  "type": "SO_SHIPPED",
                                  "title": "발주 출고",
                                  "body": "SO-2026-0012가 출고되었습니다.",
                                  "sourceType": "SALES_ORDER",
                                  "sourceNo": "SO-2026-0012",
                                  "channels": ["INAPP", "PUSH"],
                                  "read": false,
                                  "readAt": null,
                                  "createdAt": "2026-11-25T10:00:00+09:00"
                                }
                              ],
                              "page": 0,
                              "size": 20,
                              "totalElements": 1,
                              "totalPages": 1
                            }
                            """)))
    @ApiResponse(responseCode = "400", description = "조회 기간이 31일을 초과했거나 요청 값이 유효하지 않습니다.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                    examples = {
                            @ExampleObject(name = "PERIOD_TOO_LONG", value = """
                                    {
                                      "status": 400, "code": "PERIOD_TOO_LONG",
                                      "message": "조회 기간이 최대 허용 기간을 초과했습니다.",
                                      "errors": [], "traceId": "trace-001", "timestamp": "2026-11-25T10:05:00+09:00"
                                    }
                                    """),
                            @ExampleObject(name = "VALIDATION_FAILED", value = """
                                    {
                                      "status": 400, "code": "VALIDATION_FAILED", "message": "입력값을 확인해 주세요.",
                                      "errors": [], "traceId": "trace-001", "timestamp": "2026-11-25T10:05:00+09:00"
                                    }
                                    """)
                    }))
    @ApiResponse(responseCode = "403", description = "FORBIDDEN · ADMIN만 접근할 수 있습니다.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(name = "FORBIDDEN", value = """
                            {
                              "status": 403, "code": "FORBIDDEN", "message": "접근 권한이 없습니다.",
                              "errors": [], "traceId": "trace-001", "timestamp": "2026-11-25T10:05:00+09:00"
                            }
                            """)))
    @GetMapping
    public GetAdminNotificationResponse getAdminNotification(
            @Parameter(hidden = true)
            @RequestHeader(name = ROLE, required = false) String role,
            @Parameter(description = "수신자 사번. 생략하거나 빈 값이면 모든 수신자를 조회합니다.", example = "BR002")
            @RequestParam(name = "recipient", required = false) String recipient,
            @Parameter(description = "조회 시작 시각(포함). ISO 8601 오프셋 시각입니다.",
                    example = "2026-11-25T00:00:00+09:00", schema = @Schema(type = "string", format = "date-time"))
            @RequestParam(name = "from", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @Parameter(description = "조회 종료 시각(제외). 시작 시각보다 늦어야 합니다.",
                    example = "2026-11-26T00:00:00+09:00", schema = @Schema(type = "string", format = "date-time"))
            @RequestParam(name = "to", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @Parameter(description = "페이지 번호. 첫 페이지는 0입니다.")
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @Parameter(description = "페이지당 알림 수 (1~100)")
            @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        if (!"ADMIN".equals(role)) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
        return notificationService.getAdminNotification(recipient, from, to, page, size);
    }
}

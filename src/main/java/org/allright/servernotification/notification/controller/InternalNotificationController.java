package org.allright.servernotification.notification.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.allright.servernotification.global.exception.ErrorResponse;
import org.allright.servernotification.notification.dto.PublishNotificationRequest;
import org.allright.servernotification.notification.dto.PublishNotificationResponse;
import org.allright.servernotification.notification.service.NotificationService;
import org.allright.servernotification.notification.service.RecipientResolver;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "내부 알림 발행", description = "도메인 서비스에서 호출하는 내부 전용 API")
@SecurityRequirement(name = "internalToken")
@NotificationErrorResponses
@RestController
@RequestMapping("/internal/notifications")
@RequiredArgsConstructor
public class InternalNotificationController {
    private final NotificationService notificationService;
    private final RecipientResolver recipientResolver;

    @Operation(summary = "알림 발행", description = """
            역할로 조회한 활성 사용자와 직접 지정한 사번을 합쳐 수신자별로 알림 한 건을 저장합니다.
            중복 사번은 한 번만 처리합니다. 수신자가 없으면 빈 ID 목록과 0을 반환합니다.
            응답은 알림 저장 결과이며 푸시나 이메일의 실제 전달을 보장하지 않습니다.
            """)
    @ApiResponse(responseCode = "202", description = "저장된 알림 ID 목록과 수신자 수", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401",
            description = "UNAUTHENTICATED · 내부 토큰이 없거나 유효하지 않습니다. User 서비스 인증 실패 시에도 반환됩니다.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(value = """
                            {
                              "status": 401, "code": "UNAUTHENTICATED", "message": "인증이 필요합니다.",
                              "errors": [], "traceId": "trace-001", "timestamp": "2026-11-25T10:05:00+09:00"
                            }
                            """)))
    @ApiResponse(responseCode = "403",
            description = "FORBIDDEN · 수신자 조회 요청을 User 서비스가 권한 부족으로 거절했습니다.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(value = """
                            {
                              "status": 403, "code": "FORBIDDEN", "message": "접근 권한이 없습니다.",
                              "errors": [], "traceId": "trace-001", "timestamp": "2026-11-25T10:05:00+09:00"
                            }
                            """)))
    @ApiResponse(responseCode = "503", description = "UPSTREAM_UNAVAILABLE · User 서비스에서 수신자를 조회하지 못했습니다.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(value = """
                            {
                              "status": 503, "code": "UPSTREAM_UNAVAILABLE",
                              "message": "연동 서비스에 일시적으로 연결할 수 없습니다.",
                              "errors": [], "traceId": "trace-001", "timestamp": "2026-11-25T10:05:00+09:00"
                            }
                            """)))
    @PostMapping
    public ResponseEntity<PublishNotificationResponse> publish(
            @Parameter(description = "원 요청 사용자 사번", example = "HQ001")
            @RequestHeader("X-User-Id") @NotBlank String userId,
            @Parameter(description = "원 요청 추적 ID", example = "trace-001")
            @RequestHeader("X-Trace-Id") @NotBlank String traceId,
            @Valid @RequestBody PublishNotificationRequest request
    ) {
        List<String> employeeNumbers = recipientResolver.resolve(
                request.recipients(),
                userId,
                traceId
        );

        PublishNotificationResponse response = notificationService.publish(request, employeeNumbers);

        return ResponseEntity.accepted().body(response);
    }
}

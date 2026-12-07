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
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.allright.servernotification.global.exception.ErrorResponse;
import org.allright.servernotification.notification.dto.GetNotificationResponse;
import org.allright.servernotification.notification.dto.ReadAllResponse;
import org.allright.servernotification.notification.dto.UnreadCountResponse;
import org.allright.servernotification.notification.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.allright.servernotification.global.auth.AuthHeaders.EMPLOYEE_NUMBER;

@Tag(name = "내 알림", description = "로그인한 사용자의 알림 조회 및 읽음 처리")
@SecurityRequirement(name = "bearerAuth")
@SecurityRequirement(name = "localEmployee")
@NotificationErrorResponses
@RestController
@RequestMapping("/api/v1/notification/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notificationService;

    @Operation(summary = "내 알림 목록 조회", description = "INAPP 채널이 포함된 본인 알림을 생성 시각 내림차순으로 조회합니다. 생성 시각이 같으면 ID가 큰 순서로 정렬합니다.")
    @ApiResponse(responseCode = "200", description = "알림 목록과 페이지 정보", useReturnTypeSchema = true)
    @GetMapping
    public ResponseEntity<GetNotificationResponse> getNotifications(
            @Parameter(hidden = true)
            @RequestHeader(EMPLOYEE_NUMBER) @NotBlank String employeeNumber,
            @Parameter(description = "페이지 번호. 첫 페이지는 0입니다.")
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @Parameter(description = "페이지당 알림 수 (1~100)")
            @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(
                notificationService.getNotifications(employeeNumber, page, size)
        );
    }

    @Operation(summary = "안 읽은 알림 수 조회", description = "본인의 INAPP 알림 중 읽은 시각이 없는 알림을 집계합니다.")
    @ApiResponse(responseCode = "200", description = "미읽음 알림 수", useReturnTypeSchema = true)
    @GetMapping("/unread-count")
    public ResponseEntity<UnreadCountResponse> getUnreadCount(
            @Parameter(hidden = true)
            @RequestHeader(EMPLOYEE_NUMBER) @NotBlank String employeeNumber
    ) {
        return ResponseEntity.ok(
                notificationService.getUnreadCount(employeeNumber)
        );
    }

    @Operation(summary = "알림 한 건 읽음 처리", description = "채널과 관계없이 본인 알림 한 건을 읽음 처리합니다. 이미 읽은 알림은 최초 읽은 시각을 유지합니다.")
    @ApiResponse(responseCode = "200", description = "읽음 처리된 알림", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "NOTIFICATION_NOT_FOUND · 알림이 없거나 다른 사용자의 알림입니다.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(value = """
                            {
                              "status": 404, "code": "NOTIFICATION_NOT_FOUND", "message": "알림을 찾을 수 없습니다.",
                              "errors": [], "traceId": "trace-001", "timestamp": "2026-11-25T10:05:00+09:00"
                            }
                            """)))
    @PatchMapping("/{id}/read")
    public ResponseEntity<GetNotificationResponse.Content> markAsRead(
            @Parameter(hidden = true)
            @RequestHeader(EMPLOYEE_NUMBER) @NotBlank String employeeNumber,
            @Parameter(description = "알림 ID", example = "3301")
            @PathVariable("id") Long id
    ) {
        return ResponseEntity.ok(notificationService.markAsRead(employeeNumber, id));
    }

    @Operation(summary = "모든 인앱 알림 읽음 처리", description = "본인의 미읽음 INAPP 알림만 일괄 변경합니다. 기존 읽음 시각은 유지하며 새로 읽은 알림이 없으면 updatedCount는 0입니다.")
    @ApiResponse(responseCode = "200", description = "이번 요청으로 읽음 처리된 알림 수", useReturnTypeSchema = true)
    @PatchMapping("/read-all")
    public ResponseEntity<ReadAllResponse> markAllAsRead(
            @Parameter(hidden = true)
            @RequestHeader(EMPLOYEE_NUMBER) @NotBlank String employeeNumber
    ) {
        return ResponseEntity.ok(notificationService.markAllAsRead(employeeNumber));
    }


}

package org.allright.servernotification.notification.controller;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.allright.servernotification.global.exception.ErrorResponse;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

@Target(TYPE)
@Retention(RUNTIME)
@ApiResponses({
        @ApiResponse(responseCode = "400", description = "VALIDATION_FAILED · 요청 값이 유효하지 않습니다.",
                content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(value = """
                                {
                                  "status": 400, "code": "VALIDATION_FAILED", "message": "입력값을 확인해 주세요.",
                                  "errors": [], "traceId": "trace-001", "timestamp": "2026-11-25T10:05:00+09:00"
                                }
                                """))),
        @ApiResponse(responseCode = "401", description = "UNAUTHENTICATED · 인증 정보가 없거나 유효하지 않습니다.",
                content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(value = """
                                {
                                  "status": 401, "code": "UNAUTHENTICATED", "message": "인증이 필요합니다.",
                                  "errors": [], "traceId": "trace-001", "timestamp": "2026-11-25T10:05:00+09:00"
                                }
                                """))),
        @ApiResponse(responseCode = "403", description = "FORBIDDEN · 접근 권한이 없습니다.",
                content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(value = """
                                {
                                  "status": 403, "code": "FORBIDDEN", "message": "접근 권한이 없습니다.",
                                  "errors": [], "traceId": "trace-001", "timestamp": "2026-11-25T10:05:00+09:00"
                                }
                                """)))
})
@interface NotificationErrorResponses {
}

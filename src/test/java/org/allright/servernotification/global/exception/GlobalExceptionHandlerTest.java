package org.allright.servernotification.global.exception;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.context.request.ServletWebRequest;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-04T01:00:00Z"), ZoneOffset.UTC);
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler(clock);

    @Test
    void validationFailureCarriesOriginalTraceAndTimestamp() throws Exception {
        var request = new MockHttpServletRequest();
        request.addHeader("X-Trace-Id", "original-trace");

        var response = handler.handleException(
                new MissingServletRequestParameterException("type", "String"), new ServletWebRequest(request));

        var error = (ErrorResponse) response.getBody();
        assertThat(error.status()).isEqualTo(400);
        assertThat(error.code()).isEqualTo("VALIDATION_FAILED");
        assertThat(error.traceId()).isEqualTo("original-trace");
        assertThat(error.timestamp().toInstant()).isEqualTo(clock.instant());
        assertThat(error.errors()).extracting(ErrorResponse.FieldViolation::field).containsExactly("type");
    }

    @Test
    void authenticationFailureIncludesEmptyErrorsArray() {
        var response = handler.handleBusinessException(
                new BusinessException(CommonErrorCode.UNAUTHENTICATED), new ServletWebRequest(new MockHttpServletRequest()));

        var json = new JsonMapper().valueToTree(response.getBody());
        assertThat(json.path("status").asInt()).isEqualTo(401);
        assertThat(json.path("errors").isArray()).isTrue();
        assertThat(json.path("errors").size()).isZero();
    }
}

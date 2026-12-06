package org.allright.servernotification.global.config;

import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.allright.servernotification.global.exception.BusinessException;
import org.allright.servernotification.global.exception.CommonErrorCode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.Assert;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Configuration
public class InternalTokenConfig {
    @Bean
    public FilterRegistrationBean<Filter> internalTokenFilter(
            @Value("${internal.token}") String internalToken,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver
    ) {
        Assert.hasText(internalToken, "내부 인증 토큰이 필요합니다.");

        byte[] expectedToken = internalToken.getBytes(StandardCharsets.UTF_8);

        Filter filter = (request, response, chain) -> {
            HttpServletRequest httpRequest = (HttpServletRequest) request;
            HttpServletResponse httpResponse = (HttpServletResponse) response;

            String token = httpRequest.getHeader("X-Internal-Token");

            if (token == null || !MessageDigest.isEqual(
                    expectedToken,
                    token.getBytes(StandardCharsets.UTF_8)
            )) {
                exceptionResolver.resolveException(
                        httpRequest,
                        httpResponse,
                        null,
                        new BusinessException(CommonErrorCode.UNAUTHENTICATED)
                );
                return;
            }
            chain.doFilter(request, response);
        };

        FilterRegistrationBean<Filter> registration =
                new FilterRegistrationBean<>();

        registration.setFilter(filter);
        registration.addUrlPatterns("/internal/*");

        return registration;
    }
}

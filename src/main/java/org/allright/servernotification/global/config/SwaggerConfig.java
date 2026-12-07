package org.allright.servernotification.global.config;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT",
        description = "Gateway 호출용 액세스 토큰입니다. Bearer 접두사는 자동으로 붙습니다.")
@SecurityScheme(name = "localEmployee", type = SecuritySchemeType.APIKEY, in = SecuritySchemeIn.HEADER,
        paramName = "X-Employee-Number", description = "로컬에서 알림 서버를 직접 테스트할 때만 사번을 입력합니다. Gateway에서는 인증된 사번으로 대체됩니다.")
@SecurityScheme(name = "internalToken", type = SecuritySchemeType.APIKEY, in = SecuritySchemeIn.HEADER,
        paramName = "X-Internal-Token", description = "내부 서비스 간 알림 발행에 사용하는 공유 토큰입니다.")
public class SwaggerConfig {

    @Bean
    public OpenAPI notificationOpenApi() {
        return new OpenAPI()
                .addServersItem(new Server().url("/"))
                .info(new Info()
                        .title("현대 파츠 ERP 알림 API")
                        .description("""
                                사용자 API는 Gateway의 Swagger UI에서 `bearerAuth`로 인증합니다.
                                로컬 알림 서버에 직접 요청할 때는 `localEmployee`에 테스트 사번을 입력합니다.

                                내부 발행 API는 Gateway에 공개되지 않습니다. 알림 서버의 Swagger UI에서
                                `internalToken`으로 인증하고 원 요청의 사번과 추적 ID를 전달하세요.

                                사용자 API의 JWT 인증에 실패하면 Gateway가 401을 반환할 수 있습니다.
                                오류 예시는 알림 서버 기준입니다. 입력 오류의 상세 사유는 errors 배열의 field와 reason에서 확인할 수 있습니다.
                                """)
                        .version("v1"));
    }
}

package org.allright.servernotification.notification;

import org.allright.servernotification.notification.repository.NotificationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import static org.allright.servernotification.global.auth.AuthHeaders.EMPLOYEE_NUMBER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "services.user.base-url=http://users.test")
@AutoConfigureMockMvc
@Transactional
class NotificationPublishTest {

    @TestConfiguration
    static class UserApi {
        private final RestClient.Builder builder = RestClient.builder();
        private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        @Bean
        RestClient.Builder userClientBuilder() {
            return builder;
        }

        @Bean
        MockRestServiceServer userServer() {
            return server;
        }
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private MockRestServiceServer users;

    @Autowired
    private NotificationRepository notifications;

    @Value("${internal.token}")
    private String token;

    @AfterEach
    void resetUserApi() {
        users.reset();
    }

    private MockHttpServletRequestBuilder publish(String recipients) {
        return post("/internal/notifications")
                .header("X-User-Id", "HQ001")
                .header("X-Trace-Id", "trace-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "type": "SO_SHIPPED",
                          "recipients": %s,
                          "title": "발주 출고",
                          "body": "출고되었습니다.",
                          "sourceType": "SALES_ORDER",
                          "sourceNo": "SO-2026-0012",
                          "channels": ["INAPP", "PUSH"]
                        }
                        """.formatted(recipients));
    }

    private MockHttpServletRequestBuilder publishSalesOrderRequest(String role, String priority, String eventId) {
        return post("/internal/notifications")
                .header("X-Internal-Token", token)
                .header("X-User-Id", "BR001")
                .header("X-Trace-Id", "trace-so-requested")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "type": "SO_REQUESTED",
                          "priority": "%s",
                          "recipients": {"roles": ["%s"]},
                          "title": "새 발주 요청",
                          "body": "지점에서 부품 발주를 요청했습니다.",
                          "sourceType": "SALES_ORDER",
                          "sourceNo": "SO-2026-0012",
                          "channels": ["INAPP"],
                          "eventId": "%s"
                        }
                        """.formatted(priority, role, eventId));
    }

    @ParameterizedTest
    @ValueSource(strings = {"tenancyCode", "branchCode"})
    void mergesDirectAndRoleRecipientsAndForwardsTenancyCode(String tenancyCodeField) throws Exception {
        users.expect(requestTo("http://users.test/internal/users?role=BRANCH_MANAGER&status=ACTIVE&tenancyCode=WH-BR-001"))
                .andExpect(header("X-Internal-Token", token))
                .andExpect(header("X-User-Id", "HQ001"))
                .andExpect(header("X-Trace-Id", "trace-1"))
                .andRespond(withSuccess("""
                        [{"employeeNumber":"BR001","tenancyCode":"WH-BR-001"},
                         {"employeeNumber":"BR002","tenancyCode":"WH-BR-001"}]
                        """, MediaType.APPLICATION_JSON));

        long before = notifications.count();
        mvc.perform(publish("""
                        {"roles":["BRANCH_MANAGER","BRANCH_MANAGER"],"%s":"WH-BR-001",
                         "employeeNumbers":["BR001","HQ001"]}
                        """.formatted(tenancyCodeField)).header("X-Internal-Token", token))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.recipientCount").value(3))
                .andExpect(jsonPath("$.notificationIds.length()").value(3));
        users.verify();
        assertThat(notifications.count()).isEqualTo(before + 3);
    }

    @ParameterizedTest
    @CsvSource({
            "HQ_STAFF, HIGH, SO-STAFF",
            "HQ_MANAGER, URGENT, SO-MANAGER"
    })
    void publishesSalesOrderRequestToSelectedRoleAndExposesPriority(
            String role, String priority, String recipientEmployeeNumber
    ) throws Exception {
        users.expect(requestTo("http://users.test/internal/users?role=%s&status=ACTIVE".formatted(role)))
                .andRespond(withSuccess("""
                        [{"employeeNumber":"%s"}]
                        """.formatted(recipientEmployeeNumber), MediaType.APPLICATION_JSON));

        mvc.perform(publishSalesOrderRequest(role, priority, "sales:so-requested:SO-2026-0012"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.recipientCount").value(1))
                .andExpect(jsonPath("$.notificationIds.length()").value(1));

        users.verify();
        mvc.perform(get("/api/v1/notification/notifications").header(EMPLOYEE_NUMBER, recipientEmployeeNumber))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].type").value("SO_REQUESTED"))
                .andExpect(jsonPath("$.content[0].priority").value(priority))
                .andExpect(jsonPath("$.content[0].sourceType").value("SALES_ORDER"))
                .andExpect(jsonPath("$.content[0].sourceNo").value("SO-2026-0012"));
    }

    @Test
    void publishesReceiptDiscrepancyOnceToHeadOfficeManager() throws Exception {
        users.expect(once(), requestTo("http://users.test/internal/users?role=HQ_MANAGER&status=ACTIVE&tenancyCode=HQ"))
                .andRespond(withSuccess("""
                        [{"employeeNumber":"HQ001","tenancyCode":"HQ"}]
                        """, MediaType.APPLICATION_JSON));

        String requestBody = """
                {
                  "type": "SO_RECEIVED_WITH_DISCREPANCY",
                  "priority": "HIGH",
                  "recipients": {"roles": ["HQ_MANAGER"], "tenancyCode": "HQ"},
                  "title": "발주 도착 수량 차이",
                  "body": "SO-2026-0012 도착 수량이 승인 수량과 다릅니다. 사유: 누락",
                  "sourceType": "SALES_ORDER",
                  "sourceNo": "SO-2026-0012",
                  "channels": ["INAPP"],
                  "eventId": "sales:so-received-with-discrepancy:SO-2026-0012"
                }
                """;
        MockHttpServletRequestBuilder request = post("/internal/notifications")
                .header("X-Internal-Token", token)
                .header("X-User-Id", "BR001")
                .header("X-Trace-Id", "trace-so-received")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody);
        long before = notifications.count();
        String firstResponse = mvc.perform(request)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.recipientCount").value(1))
                .andExpect(jsonPath("$.notificationIds.length()").value(1))
                .andReturn().getResponse().getContentAsString();
        mvc.perform(request)
                .andExpect(status().isAccepted())
                .andExpect(content().json(firstResponse));

        users.verify();
        assertThat(notifications.count()).isEqualTo(before + 1);
        mvc.perform(get("/api/v1/notification/notifications").header(EMPLOYEE_NUMBER, "HQ001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].type").value("SO_RECEIVED_WITH_DISCREPANCY"))
                .andExpect(jsonPath("$.content[0].sourceNo").value("SO-2026-0012"));
        mvc.perform(get("/api/v1/notification/notifications").header(EMPLOYEE_NUMBER, "BR001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void repeatedEventReturnsOriginalNotificationIdsWithoutLookingUpRecipientsAgain() throws Exception {
        users.expect(once(), requestTo("http://users.test/internal/users?role=HQ_STAFF&status=ACTIVE"))
                .andRespond(withSuccess("""
                        [{"employeeNumber":"SO-STAFF"}]
                        """, MediaType.APPLICATION_JSON));

        long before = notifications.count();
        String eventId = "sales:so-requested:SO-2026-0012";
        String firstResponse = mvc.perform(publishSalesOrderRequest("HQ_STAFF", "HIGH", eventId))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.recipientCount").value(1))
                .andExpect(jsonPath("$.notificationIds.length()").value(1))
                .andReturn().getResponse().getContentAsString();

        mvc.perform(publishSalesOrderRequest("HQ_STAFF", "HIGH", eventId))
                .andExpect(status().isAccepted())
                .andExpect(content().json(firstResponse));

        users.verify();
        assertThat(notifications.count()).isEqualTo(before + 1);
    }

    @Test
    void rejectsMissingOrInvalidTokenBeforeSaving() throws Exception {
        long before = notifications.count();
        String direct = "{\"employeeNumbers\":[\"BR001\"]}";
        mvc.perform(publish(direct)).andExpect(status().isUnauthorized());
        mvc.perform(publish(direct).header("X-Internal-Token", "wrong-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.traceId").value("trace-1"))
                .andExpect(jsonPath("$.errors").isArray());
        assertThat(notifications.count()).isEqualTo(before);
    }

    @Test
    void rejectsMissingSelectorsButAcceptsAQueryWithNoMatches() throws Exception {
        mvc.perform(publish("{}").header("X-Internal-Token", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("recipients"));

        users.expect(requestTo("http://users.test/internal/users?role=HQ_MANAGER&status=ACTIVE"))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
        mvc.perform(publish("{\"roles\":[\"HQ_MANAGER\"]}").header("X-Internal-Token", token))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.recipientCount").value(0));
        users.verify();
    }

    @Test
    void rejectsInvalidUserResponseBeforeSaving() throws Exception {
        users.expect(requestTo("http://users.test/internal/users?role=HQ_MANAGER&status=ACTIVE"))
                .andRespond(withSuccess("[{}]", MediaType.APPLICATION_JSON));
        long before = notifications.count();
        mvc.perform(publish("{\"roles\":[\"HQ_MANAGER\"]}").header("X-Internal-Token", token))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("UPSTREAM_UNAVAILABLE"));
        users.verify();
        assertThat(notifications.count()).isEqualTo(before);
    }

    @Test
    void failedLookupDoesNotPublishToOnlySomeRecipients() throws Exception {
        users.expect(requestTo("http://users.test/internal/users?role=HQ_MANAGER&status=ACTIVE"))
                .andRespond(withStatus(HttpStatus.FORBIDDEN));
        long before = notifications.count();
        mvc.perform(publish("""
                        {"roles":["HQ_MANAGER"],"employeeNumbers":["BR001"]}
                        """).header("X-Internal-Token", token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        users.verify();
        assertThat(notifications.count()).isEqualTo(before);
    }
}

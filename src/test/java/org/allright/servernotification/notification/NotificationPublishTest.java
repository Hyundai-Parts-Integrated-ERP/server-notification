package org.allright.servernotification.notification;

import org.allright.servernotification.notification.repository.NotificationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

    @Test
    void mergesDirectAndRoleRecipientsAndForwardsHeaders() throws Exception {
        users.expect(requestTo("http://users.test/internal/users?role=BRANCH_MANAGER&status=ACTIVE&branchCode=BR-GN01"))
                .andExpect(header("X-Internal-Token", token))
                .andExpect(header("X-User-Id", "HQ001"))
                .andExpect(header("X-Trace-Id", "trace-1"))
                .andRespond(withSuccess("""
                        [{"employeeNumber":"BR001"},{"employeeNumber":"BR002"}]
                        """, MediaType.APPLICATION_JSON));

        long before = notifications.count();
        mvc.perform(publish("""
                        {"roles":["BRANCH_MANAGER","BRANCH_MANAGER"],"branchCode":"BR-GN01",
                         "employeeNumbers":["BR001","HQ001"]}
                        """).header("X-Internal-Token", token))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.recipientCount").value(3))
                .andExpect(jsonPath("$.notificationIds.length()").value(3));
        users.verify();
        assertThat(notifications.count()).isEqualTo(before + 3);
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

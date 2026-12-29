package com.bank.user;

import com.bank.AbstractUserServiceIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("GET /api/users")
class GetUsersIntegrationTest extends AbstractUserServiceIntegrationTest {

    @Test
    @DisplayName("200: ADMIN получает всех пользователей, отсортированных по id, со счетами")
    void adminReceivesAllUsersOrderedById() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andReturn();

        JsonNode body = readBody(result);
        assertThat(body).hasSize(3);
        assertThat(body.get(0).get("login").asText()).isEqualTo(ADMIN_LOGIN);
        assertThat(body.get(1).get("login").asText()).isEqualTo(MANAGER_LOGIN);
        assertThat(body.get(2).get("login").asText()).isEqualTo(USER_LOGIN);

        for (JsonNode node : body) {
            long id = node.get("id").asLong();
            assertThat(node.get("bills")).hasSize(1);
            assertThat(node.get("bills").get(0).get("userId").asLong()).isEqualTo(id);
            assertThat(node.get("bills").get(0).get("moneyAmount").decimalValue())
                    .isEqualByComparingTo(DEFAULT_BALANCE);
        }
    }

    @Test
    @DisplayName("403 для USER, 401 без токена")
    void listIsUnavailableForUserAndAnonymous() throws Exception {
        expectError(mockMvc.perform(get("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))),
                403, ERROR_FORBIDDEN);
        expectError(mockMvc.perform(get("/api/users")), 401, ERROR_UNAUTHORIZED);
    }
}

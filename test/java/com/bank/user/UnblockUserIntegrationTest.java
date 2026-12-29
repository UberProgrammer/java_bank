package com.bank.user;

import com.bank.AbstractUserServiceIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("POST /api/users/{userId}/unblock")
class UnblockUserIntegrationTest extends AbstractUserServiceIntegrationTest {

    @Test
    @DisplayName("200: ADMIN разблокирует пользователя, вход снова работает")
    void adminUnblocksUser() throws Exception {
        blockInDb(user);

        mockMvc.perform(post("/api/users/" + user.getId() + "/unblock")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(user.getId()))
                .andExpect(jsonPath("$.login").value(USER_LOGIN))
                .andExpect(jsonPath("$.blocked").value(false))
                .andExpect(jsonPath("$.bills.length()").value(1));

        assertThat(reload(user).isBlocked()).isFalse();
        mockMvc.perform(postJson("/api/auth/login", loginRequest(USER_LOGIN, USER_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    @DisplayName("409: пользователь не заблокирован")
    void unblockingNotBlockedUserReturns409() throws Exception {
        expectError(mockMvc.perform(post("/api/users/" + user.getId() + "/unblock")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))),
                409, ERROR_NOT_BLOCKED);

        assertThat(reload(user).isBlocked()).isFalse();
    }

    @Test
    @DisplayName("403: MANAGER не может разблокировать пользователя")
    void nonAdminCannotUnblock() throws Exception {
        blockInDb(user);

        expectError(mockMvc.perform(post("/api/users/" + user.getId() + "/unblock")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken))),
                403, ERROR_FORBIDDEN);

        assertThat(reload(user).isBlocked()).isTrue();
    }
}

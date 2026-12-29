package com.bank.user;

import com.bank.AbstractUserServiceIntegrationTest;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("POST /api/auth/login")
class AuthLoginIntegrationTest extends AbstractUserServiceIntegrationTest {

    @Test
    @DisplayName("200: верный логин и пароль возвращают JWT с uid и ролью")
    void loginReturnsTokenWithUserClaims() throws Exception {
        MvcResult result = mockMvc.perform(postJson("/api/auth/login",
                        loginRequest(MANAGER_LOGIN, MANAGER_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String token = readBody(result).get("token").asText();
        Claims claims = jwtService.parseToken(token);
        assertThat(claims.getSubject()).isEqualTo(MANAGER_LOGIN);
        assertThat(((Number) claims.get("uid")).longValue()).isEqualTo(manager.getId());
        assertThat(claims.get("role", String.class)).isEqualTo(Role.MANAGER.name());

        // выданный токен принимается защищённым эндпойнтом
        mockMvc.perform(get("/api/users").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    @DisplayName("400: пустой логин или пароль")
    void blankCredentialsReturn400() throws Exception {
        expectError(mockMvc.perform(postJson("/api/auth/login",
                        "{\"login\":\"\",\"password\":\"user123\"}")),
                400, ERROR_LOGIN_PASSWORD_REQUIRED);
        expectError(mockMvc.perform(postJson("/api/auth/login",
                        "{\"login\":\"user\",\"password\":\"\"}")),
                400, ERROR_LOGIN_PASSWORD_REQUIRED);
    }

    @Test
    @DisplayName("401: неверный логин или пароль")
    void wrongCredentialsReturn401() throws Exception {
        expectError(mockMvc.perform(postJson("/api/auth/login",
                        loginRequest("nobody", USER_PASSWORD))),
                401, ERROR_INVALID_CREDENTIALS);
        expectError(mockMvc.perform(postJson("/api/auth/login",
                        loginRequest(USER_LOGIN, "wrong-password"))),
                401, ERROR_INVALID_CREDENTIALS);
    }

    @Test
    @DisplayName("403: заблокированный пользователь не может войти")
    void blockedUserCannotLogin() throws Exception {
        blockInDb(user);

        expectError(mockMvc.perform(postJson("/api/auth/login",
                        loginRequest(USER_LOGIN, USER_PASSWORD))),
                403, ERROR_BLOCKED);
    }
}

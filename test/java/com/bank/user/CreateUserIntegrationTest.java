package com.bank.user;

import com.bank.AbstractUserServiceIntegrationTest;
import com.bank.bill.Bill;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("POST /api/users")
class CreateUserIntegrationTest extends AbstractUserServiceIntegrationTest {

    @Test
    @DisplayName("201: анонимная регистрация создаёт USER со счётом и хешированным паролем")
    void anonymousRegistrationCreatesUserWithBill() throws Exception {
        MvcResult result = mockMvc.perform(postJson("/api/users",
                        Map.of("login", "newbie", "password", "secret123")))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.login").value("newbie"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.blocked").value(false))
                .andExpect(jsonPath("$.bills.length()").value(1))
                .andReturn();

        JsonNode body = readBody(result);
        long id = body.get("id").asLong();
        assertThat(body.get("bills").get(0).get("moneyAmount").decimalValue())
                .isEqualByComparingTo(DEFAULT_BALANCE);

        // проверяем, что ORM действительно сохранил пользователя и счёт в PostgreSQL
        User saved = findUser("newbie");
        assertThat(saved.getId()).isEqualTo(id);
        assertThat(saved.getRole()).isEqualTo(Role.USER);
        assertThat(saved.isBlocked()).isFalse();
        assertThat(saved.getPasswordHash()).isNotEqualTo("secret123");
        assertThat(passwordEncoder.matches("secret123", saved.getPasswordHash())).isTrue();

        List<Bill> bills = billRepository.findAllByOwnerIdOrderByIdAsc(saved.getId());
        assertThat(bills).hasSize(1);
        assertThat(bills.get(0).getMoneyAmount()).isEqualByComparingTo(DEFAULT_BALANCE);
        assertThat(bills.get(0).getOwner().getId()).isEqualTo(saved.getId());

        assertThat(userRepository.count()).isEqualTo(4);
        assertThat(billRepository.count()).isEqualTo(4);
    }

    @Test
    @DisplayName("201: ADMIN задаёт роль; остальные не могут указать role (403)")
    void onlyAdminCanSpecifyRole() throws Exception {
        mockMvc.perform(postJson("/api/users", adminToken,
                        "{\"login\":\"newbie\",\"password\":\"secret123\",\"role\":\"MANAGER\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("MANAGER"));

        assertThat(findUser("newbie").getRole()).isEqualTo(Role.MANAGER);

        expectError(mockMvc.perform(postJson("/api/users", managerToken,
                        "{\"login\":\"other\",\"password\":\"secret123\",\"role\":\"ADMIN\"}")),
                403, ERROR_FORBIDDEN);
        assertThat(userRepository.existsByLogin("other")).isFalse();
    }

    @Test
    @DisplayName("409: логин уже занят")
    void duplicateLoginReturns409() throws Exception {
        expectError(mockMvc.perform(postJson("/api/users",
                        Map.of("login", USER_LOGIN, "password", "secret123"))),
                409, ERROR_DUPLICATE_LOGIN);

        assertThat(userRepository.count()).isEqualTo(3);
        assertThat(billRepository.count()).isEqualTo(3);
    }

    @Test
    @DisplayName("400: пустой логин, короткий пароль, недопустимая роль")
    void invalidDataReturns400() throws Exception {
        expectError(mockMvc.perform(postJson("/api/users",
                        Map.of("login", "", "password", "secret123"))),
                400, ERROR_EMPTY_LOGIN);
        expectError(mockMvc.perform(postJson("/api/users",
                        Map.of("login", "newbie", "password", "12345"))),
                400, ERROR_SHORT_PASSWORD);
        expectError(mockMvc.perform(postJson("/api/users", adminToken,
                        "{\"login\":\"newbie\",\"password\":\"secret123\",\"role\":\"SUPER\"}")),
                400, ERROR_INVALID_ROLE);

        assertThat(userRepository.existsByLogin("newbie")).isFalse();
    }
}

package com.bank.user;

import com.bank.AbstractUserServiceIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("PUT /api/users/{userId}/role")
class AssignRoleIntegrationTest extends AbstractUserServiceIntegrationTest {

    @Test
    @DisplayName("200: ADMIN меняет роль пользователя, изменение сохраняется в БД")
    void adminAssignsRole() throws Exception {
        mockMvc.perform(putJson("/api/users/" + user.getId() + "/role", adminToken,
                        Map.of("role", "MANAGER")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(user.getId()))
                .andExpect(jsonPath("$.login").value(USER_LOGIN))
                .andExpect(jsonPath("$.role").value("MANAGER"))
                .andExpect(jsonPath("$.bills.length()").value(1));

        assertThat(reload(user).getRole()).isEqualTo(Role.MANAGER);
        assertThat(reload(admin).getRole()).isEqualTo(Role.ADMIN);
        assertThat(billRepository.count()).isEqualTo(3);
    }

    @Test
    @DisplayName("400: нельзя изменить роль самому себе")
    void adminCannotChangeOwnRole() throws Exception {
        expectError(mockMvc.perform(putJson("/api/users/" + admin.getId() + "/role", adminToken,
                        Map.of("role", "USER"))),
                400, ERROR_SELF_ROLE);

        assertThat(reload(admin).getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    @DisplayName("400: пустая или недопустимая роль")
    void invalidRoleReturns400() throws Exception {
        expectError(mockMvc.perform(putJson("/api/users/" + user.getId() + "/role", adminToken,
                        "{\"role\":null}")),
                400, ERROR_INVALID_ROLE);
        expectError(mockMvc.perform(putJson("/api/users/" + user.getId() + "/role", adminToken,
                        "{\"role\":\"SUPER\"}")),
                400, ERROR_INVALID_ROLE);
        expectError(mockMvc.perform(putJson("/api/users/" + user.getId() + "/role", adminToken,
                        "{\"role\":1}")),
                400, ERROR_INVALID_ROLE);

        assertThat(reload(user).getRole()).isEqualTo(Role.USER);
    }

    @Test
    @DisplayName("403: MANAGER и USER не могут менять роли")
    void nonAdminCannotAssignRole() throws Exception {
        expectError(mockMvc.perform(putJson("/api/users/" + user.getId() + "/role", managerToken,
                        Map.of("role", "ADMIN"))),
                403, ERROR_FORBIDDEN);
        expectError(mockMvc.perform(putJson("/api/users/" + user.getId() + "/role", userToken,
                        Map.of("role", "ADMIN"))),
                403, ERROR_FORBIDDEN);

        assertThat(reload(user).getRole()).isEqualTo(Role.USER);
        assertThat(reload(manager).getRole()).isEqualTo(Role.MANAGER);
    }

    @Test
    @DisplayName("404: пользователь не найден")
    void missingUserReturns404() throws Exception {
        long missingId = user.getId() + 1000;

        expectError(mockMvc.perform(putJson("/api/users/" + missingId + "/role", adminToken,
                        Map.of("role", "MANAGER"))),
                404, ERROR_USER_NOT_FOUND);
    }
}

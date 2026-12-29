package com.bank.user;

import com.bank.AbstractUserServiceIntegrationTest;
import com.bank.bill.Bill;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("POST /api/users/{userId}/block")
class BlockUserIntegrationTest extends AbstractUserServiceIntegrationTest {

    @Test
    @DisplayName("200: ADMIN блокирует пользователя, счёт и баланс сохраняются")
    void adminBlocksUser() throws Exception {
        mockMvc.perform(post("/api/users/" + user.getId() + "/block")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(user.getId()))
                .andExpect(jsonPath("$.login").value(USER_LOGIN))
                .andExpect(jsonPath("$.blocked").value(true))
                .andExpect(jsonPath("$.bills.length()").value(1));

        assertThat(reload(user).isBlocked()).isTrue();
        assertThat(billRepository.count()).isEqualTo(3);
        Bill bill = billRepository.findAllByOwnerIdOrderByIdAsc(user.getId()).get(0);
        assertThat(bill.getMoneyAmount()).isEqualByComparingTo(DEFAULT_BALANCE);
    }

    @Test
    @DisplayName("403: заблокированный пользователь не входит и старый токен не работает")
    void blockedUserCannotLoginOrUseOldToken() throws Exception {
        mockMvc.perform(post("/api/users/" + manager.getId() + "/block")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk());

        expectError(mockMvc.perform(postJson("/api/auth/login",
                        loginRequest(MANAGER_LOGIN, MANAGER_PASSWORD))),
                403, ERROR_BLOCKED);
        expectError(mockMvc.perform(get("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken))),
                403, ERROR_BLOCKED);
    }

    @Test
    @DisplayName("409: повторная блокировка уже заблокированного пользователя")
    void blockingAlreadyBlockedUserReturns409() throws Exception {
        blockInDb(user);

        expectError(mockMvc.perform(post("/api/users/" + user.getId() + "/block")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))),
                409, ERROR_ALREADY_BLOCKED);

        assertThat(reload(user).isBlocked()).isTrue();
    }

    @Test
    @DisplayName("400: нельзя заблокировать самого себя")
    void adminCannotBlockSelf() throws Exception {
        expectError(mockMvc.perform(post("/api/users/" + admin.getId() + "/block")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))),
                400, ERROR_SELF_BLOCK);

        assertThat(reload(admin).isBlocked()).isFalse();
    }
}

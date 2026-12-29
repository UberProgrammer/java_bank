package com.bank.user.dto;

import com.bank.user.Role;

public record CreateUserRequest(String login, String password, Role role) {
}

package com.bank.user.dto;

import com.bank.user.Role;

import java.math.BigDecimal;
import java.util.List;

public record UserResponse(
        Long id,
        String login,
        Role role,
        boolean blocked,
        BigDecimal commissionPercent,
        List<BillResponse> bills
) {
}

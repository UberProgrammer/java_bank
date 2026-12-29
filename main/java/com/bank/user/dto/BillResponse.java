package com.bank.user.dto;

import java.math.BigDecimal;

public record BillResponse(Long id, Long userId, BigDecimal moneyAmount) {
}

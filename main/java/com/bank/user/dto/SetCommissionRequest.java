package com.bank.user.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.math.BigDecimal;

public class SetCommissionRequest {

    private BigDecimal commissionPercent;
    private boolean commissionPercentPresent;

    public BigDecimal getCommissionPercent() {
        return commissionPercent;
    }

    public void setCommissionPercent(BigDecimal commissionPercent) {
        this.commissionPercent = commissionPercent;
        this.commissionPercentPresent = true;
    }

    @JsonIgnore
    public boolean isCommissionPercentPresent() {
        return commissionPercentPresent;
    }
}

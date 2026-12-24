package com.epam.erms.domain;

public enum ClaimStatus {
    DRAFT, SUBMITTED, MANAGER_APPROVED, FINANCE_APPROVED, SENT_BACK, REJECTED, PAID, CANCELLED;

    public boolean editable() {
        return this == DRAFT || this == SENT_BACK;
    }
}

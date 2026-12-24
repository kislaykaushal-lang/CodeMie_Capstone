package com.epam.elms.common;

import com.epam.elms.domain.AccrualMethod;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record LeaveTypeRequest(
        @NotBlank @Size(max = 50) String name,
        boolean paid,
        boolean balanceControlled,
        @NotNull @PositiveOrZero @Digits(integer = 3, fraction = 2) BigDecimal annualEntitlement,
        @NotNull AccrualMethod accrualMethod,
        @NotNull @PositiveOrZero @Digits(integer = 3, fraction = 2) BigDecimal carryForwardLimit,
        @PositiveOrZero Integer maxConsecutiveDays,
        @PositiveOrZero int minNoticeDays,
        @PositiveOrZero int backdatingWindowDays) {
}

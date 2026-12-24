package com.epam.elms.web;

import com.epam.elms.common.ApiException;
import com.epam.elms.domain.Balance;
import com.epam.elms.service.AccessService;
import com.epam.elms.service.AccrualService;
import com.epam.elms.service.BalanceService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/balances")
public class BalanceController {
    private final BalanceService balances;
    private final AccrualService accrual;
    private final AccessService access;
    private final Clock clock;

    public record Adjustment(@NotNull Long leaveTypeId, @Min(2000) @Max(2100) int year,
                             @NotNull @Digits(integer = 3, fraction = 2) BigDecimal amount,
                             @NotBlank @Size(max = 500) String reason) {
    }

    public record Allocation(@Min(2000) @Max(2100) int year) {
    }

    public record Accrual(@NotNull YearMonth yearMonth) {
    }

    public record CarryForward(@Min(2000) @Max(2100) int fromYear, int toYear) {
    }

    public BalanceController(BalanceService balances, AccrualService accrual, AccessService access, Clock clock) {
        this.balances = balances;
        this.accrual = accrual;
        this.access = access;
        this.clock = clock;
    }

    @GetMapping("/{employeeId}")
    public List<Balance> list(@PathVariable Long employeeId,
                              @RequestParam(required = false) Integer year,
                              @RequestParam(required = false) Long leaveTypeId) {
        access.requireRead(employeeId);
        return balances.list(employeeId, year == null ? LocalDate.now(clock).getYear() : year, leaveTypeId);
    }

    @PostMapping("/{employeeId}/adjust")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public Balance adjust(@PathVariable Long employeeId, @Valid @RequestBody Adjustment body) {
        return balances.adjust(employeeId, body.leaveTypeId(), body.year(), body.amount(), body.reason());
    }

    @PostMapping("/allocate")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public Map<String, String> allocate(@Valid @RequestBody Allocation body) {
        accrual.allocate(body.year());
        return Map.of("message", "Allocated");
    }

    @PostMapping("/accrue")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public Map<String, String> accrue(@Valid @RequestBody Accrual body) {
        accrual.accrue(body.yearMonth());
        return Map.of("message", "Accrued");
    }

    @PostMapping("/carry-forward")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public Map<String, String> carryForward(@Valid @RequestBody CarryForward body) {
        if (body.toYear() != body.fromYear() + 1) {
            throw ApiException.badRequest("INVALID_PERIOD", "toYear must follow fromYear");
        }
        accrual.carryForward(body.fromYear());
        return Map.of("message", "Carried forward");
    }
}

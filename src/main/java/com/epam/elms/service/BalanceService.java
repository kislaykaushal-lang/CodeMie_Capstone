package com.epam.elms.service;

import com.epam.elms.common.ApiException;
import com.epam.elms.domain.Balance;
import com.epam.elms.repository.BalanceRepository;
import com.epam.elms.repository.EmployeeRepository;
import com.epam.elms.repository.LeaveTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Callers that mutate balances must hold the employee row lock (see EmployeeRepository.lockById). */
@Service
@Transactional
public class BalanceService {
    private final BalanceRepository balances;
    private final EmployeeRepository employees;
    private final LeaveTypeRepository leaveTypes;
    private final AuditService audit;

    public BalanceService(BalanceRepository balances, EmployeeRepository employees,
                          LeaveTypeRepository leaveTypes, AuditService audit) {
        this.balances = balances;
        this.employees = employees;
        this.leaveTypes = leaveTypes;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<Balance> list(Long employeeId, int year, Long leaveTypeId) {
        return balances.findByEmployeeIdAndYear(employeeId, year).stream()
                .filter(b -> leaveTypeId == null || b.leaveTypeId.equals(leaveTypeId))
                .toList();
    }

    public Balance getOrCreate(Long employeeId, Long leaveTypeId, int year) {
        return balances.findByEmployeeIdAndLeaveTypeIdAndYear(employeeId, leaveTypeId, year).orElseGet(() -> {
            Balance balance = new Balance();
            balance.employeeId = employeeId;
            balance.leaveTypeId = leaveTypeId;
            balance.year = year;
            return balances.save(balance);
        });
    }

    public void reserve(Long employeeId, Long leaveTypeId, int year, BigDecimal days) {
        Balance balance = balances.findByEmployeeIdAndLeaveTypeIdAndYear(employeeId, leaveTypeId, year)
                .filter(b -> b.getAvailable().compareTo(days) >= 0)
                .orElseThrow(() -> ApiException.conflict("INSUFFICIENT_BALANCE", "Available balance is insufficient"));
        change(balance, "RESERVE_BALANCE", () -> balance.pending = balance.pending.add(days));
    }

    public void consume(Long employeeId, Long leaveTypeId, int year, BigDecimal days) {
        Balance balance = getOrCreate(employeeId, leaveTypeId, year);
        change(balance, "CONSUME_BALANCE", () -> {
            balance.pending = balance.pending.subtract(days);
            balance.used = balance.used.add(days);
        });
    }

    public void releasePending(Long employeeId, Long leaveTypeId, int year, BigDecimal days) {
        Balance balance = getOrCreate(employeeId, leaveTypeId, year);
        change(balance, "RELEASE_BALANCE", () -> balance.pending = balance.pending.subtract(days));
    }

    public void restoreUsed(Long employeeId, Long leaveTypeId, int year, BigDecimal days) {
        Balance balance = getOrCreate(employeeId, leaveTypeId, year);
        change(balance, "RESTORE_BALANCE", () -> balance.used = balance.used.subtract(days));
    }

    public Balance adjust(Long employeeId, Long leaveTypeId, int year, BigDecimal amount, String reason) {
        if (amount == null || amount.signum() == 0 || reason == null || reason.isBlank()) {
            throw ApiException.badRequest("INVALID_ADJUSTMENT", "A non-zero amount and a reason are required");
        }
        employees.lockById(employeeId).orElseThrow(() -> ApiException.notFound("Employee"));
        if (leaveTypes.findById(leaveTypeId).filter(t -> t.balanceControlled).isEmpty()) {
            throw ApiException.badRequest("INVALID_LEAVE_TYPE", "A balance-controlled leave type is required");
        }
        Balance balance = getOrCreate(employeeId, leaveTypeId, year);
        if (balance.getAvailable().add(amount).signum() < 0) {
            throw ApiException.conflict("NEGATIVE_BALANCE", "Adjustment would make the available balance negative");
        }
        String old = audit.snapshot(balance);
        balance.adjustment = balance.adjustment.add(amount);
        audit.record("ADJUST_BALANCE", "Balance", balance.id, old,
                Map.of("balance", balance, "adjustmentAmount", amount, "adjustmentReason", reason));
        return balance;
    }

    public void change(Balance balance, String action, Runnable mutation) {
        String old = audit.snapshot(balance);
        mutation.run();
        audit.record(action, "Balance", balance.id, old, balance);
    }
}

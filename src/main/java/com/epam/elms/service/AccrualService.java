package com.epam.elms.service;

import com.epam.elms.common.ApiException;
import com.epam.elms.domain.*;
import com.epam.elms.repository.BalanceRepository;
import com.epam.elms.repository.EmployeeRepository;
import com.epam.elms.repository.LeaveTypeRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.List;

@Service
@Transactional
public class AccrualService {
    private final EmployeeRepository employees;
    private final LeaveTypeRepository leaveTypes;
    private final BalanceRepository balances;
    private final BalanceService balanceService;
    private final Clock clock;

    public AccrualService(EmployeeRepository employees, LeaveTypeRepository leaveTypes, BalanceRepository balances,
                          BalanceService balanceService, Clock clock) {
        this.employees = employees;
        this.leaveTypes = leaveTypes;
        this.balances = balances;
        this.balanceService = balanceService;
        this.clock = clock;
    }

    /** entitlement * months / 12, rounded once so that twelve months equal the entitlement exactly. */
    static BigDecimal share(BigDecimal entitlement, int months) {
        return entitlement.multiply(BigDecimal.valueOf(months)).divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
    }

    public void allocate(int year) {
        requireNotBeyondNextYear(year);
        for (Employee employee : employees.findByActiveTrue()) {
            employees.lockById(employee.id);
            for (LeaveType type : controlledTypes()) {
                if (type.accrualMethod == AccrualMethod.UPFRONT) {
                    allocateUpfront(employee, type, year);
                }
            }
        }
    }

    public void accrue(YearMonth month) {
        if (month.isAfter(YearMonth.now(clock))) {
            throw ApiException.badRequest("INVALID_PERIOD", "Future months cannot be accrued");
        }
        for (Employee employee : employees.findByActiveTrue()) {
            employees.lockById(employee.id);
            for (LeaveType type : controlledTypes()) {
                if (type.accrualMethod == AccrualMethod.MONTHLY) {
                    accrueMonthly(employee, type, month);
                }
            }
        }
    }

    public void carryForward(int fromYear) {
        if (fromYear >= Year.now(clock).getValue()) {
            throw ApiException.badRequest("INVALID_PERIOD", "Only a completed year can be carried forward");
        }
        for (Employee employee : employees.findByActiveTrue()) {
            employees.lockById(employee.id);
            for (LeaveType type : controlledTypes()) {
                balances.findByEmployeeIdAndLeaveTypeIdAndYear(employee.id, type.id, fromYear)
                        .filter(source -> !source.carryForwardDone)
                        .ifPresent(source -> {
                            BigDecimal amount = source.getAvailable().max(BigDecimal.ZERO).min(type.carryForwardLimit);
                            Balance target = balanceService.getOrCreate(employee.id, type.id, fromYear + 1);
                            balanceService.change(target, "CARRY_FORWARD",
                                    () -> target.carriedForward = target.carriedForward.add(amount));
                            source.carryForwardDone = true;
                        });
            }
        }
    }

    /** Initial balances for a newly created employee. */
    public void allocateNewEmployee(Employee employee) {
        YearMonth now = YearMonth.now(clock);
        for (LeaveType type : controlledTypes()) {
            if (type.accrualMethod == AccrualMethod.UPFRONT) {
                allocateUpfront(employee, type, Math.max(now.getYear(), employee.joiningDate.getYear()));
            } else {
                accrueMonthly(employee, type, now);
            }
        }
    }

    @Scheduled(cron = "${elms.accrual.cron}", zone = "${elms.zone}")
    public void scheduledRun() {
        YearMonth now = YearMonth.now(clock);
        if (now.getMonth() == Month.JANUARY) {
            accrue(now.minusMonths(1));
            carryForward(now.getYear() - 1);
        }
        allocate(now.getYear());
        accrue(now);
    }

    private void allocateUpfront(Employee employee, LeaveType type, int year) {
        if (year < employee.joiningDate.getYear()) {
            return;
        }
        Balance balance = balanceService.getOrCreate(employee.id, type.id, year);
        if (balance.allocated || balance.accrued.signum() > 0) {
            return;
        }
        int months = 13 - firstMonth(employee, year);
        balanceService.change(balance, "ALLOCATE_BALANCE", () -> {
            balance.entitled = share(type.annualEntitlement, months);
            balance.allocated = true;
        });
    }

    private void accrueMonthly(Employee employee, LeaveType type, YearMonth month) {
        int year = month.getYear();
        int first = firstMonth(employee, year);
        if (year < employee.joiningDate.getYear() || month.getMonthValue() < first) {
            return;
        }
        Balance balance = balanceService.getOrCreate(employee.id, type.id, year);
        if (balance.allocated || balance.lastAccruedMonth >= month.getMonthValue()) {
            return;
        }
        balanceService.change(balance, "ACCRUE_BALANCE", () -> {
            for (int m = Math.max(first, balance.lastAccruedMonth + 1); m <= month.getMonthValue(); m++) {
                int index = m - first + 1;
                balance.accrued = balance.accrued.add(
                        share(type.annualEntitlement, index).subtract(share(type.annualEntitlement, index - 1)));
            }
            balance.lastAccruedMonth = month.getMonthValue();
        });
    }

    private static int firstMonth(Employee employee, int year) {
        return employee.joiningDate.getYear() == year ? employee.joiningDate.getMonthValue() : 1;
    }

    private List<LeaveType> controlledTypes() {
        return leaveTypes.findByActive(true).stream().filter(t -> t.balanceControlled).toList();
    }

    private void requireNotBeyondNextYear(int year) {
        if (year > Year.now(clock).getValue() + 1) {
            throw ApiException.badRequest("INVALID_PERIOD", "Year is too far in the future");
        }
    }
}

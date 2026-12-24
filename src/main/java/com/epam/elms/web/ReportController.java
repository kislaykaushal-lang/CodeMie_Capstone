package com.epam.elms.web;

import com.epam.elms.common.Pages;
import com.epam.elms.domain.Balance;
import com.epam.elms.domain.LeaveRequest;
import com.epam.elms.domain.RequestStatus;
import com.epam.elms.service.LeaveRequestService;
import com.epam.elms.service.ReportService;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.Clock;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final ReportService service;
    private final Clock clock;

    public ReportController(ReportService service, Clock clock) {
        this.service = service;
        this.clock = clock;
    }

    @GetMapping("/leave-history")
    @PreAuthorize("hasAnyRole('MANAGER','HR_ADMIN')")
    public Page<LeaveRequest> leaveHistory(@RequestParam(required = false) Long employeeId,
                                           @RequestParam(required = false) Long departmentId,
                                           @RequestParam(required = false) Long leaveTypeId,
                                           @RequestParam(required = false) RequestStatus status,
                                           @RequestParam(required = false) LocalDate startDate,
                                           @RequestParam(required = false) LocalDate endDate,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return service.leaveHistory(new LeaveRequestService.Filter(
                employeeId, departmentId, leaveTypeId, status, startDate, endDate), Pages.of(page, size));
    }

    @GetMapping("/balance-summary")
    public Page<Balance> balanceSummary(@RequestParam(required = false) Long employeeId,
                                        @RequestParam(required = false) Long departmentId,
                                        @RequestParam(required = false) Long leaveTypeId,
                                        @RequestParam(required = false) Integer year,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
        return service.balanceSummary(employeeId, departmentId, leaveTypeId,
                year == null ? LocalDate.now(clock).getYear() : year, Pages.of(page, size));
    }

    @GetMapping("/team-absence")
    @PreAuthorize("hasAnyRole('MANAGER','HR_ADMIN')")
    public Page<ReportService.AbsenceEntry> teamAbsence(@RequestParam(required = false) Long departmentId,
                                                        @RequestParam LocalDate startDate,
                                                        @RequestParam LocalDate endDate,
                                                        @RequestParam(defaultValue = "0") int page,
                                                        @RequestParam(defaultValue = "20") int size) {
        return service.teamAbsence(departmentId, startDate, endDate, Pages.of(page, size));
    }
}

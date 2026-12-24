package com.epam.erms.web;

import com.epam.erms.common.PageResponse;
import com.epam.erms.domain.Claim;
import com.epam.erms.domain.ClaimStatus;
import com.epam.erms.security.CurrentUser;
import com.epam.erms.service.ReportService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ReportController {
    private final ReportService reports;

    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    @GetMapping("/claims/search")
    public PageResponse<Claim> search(@AuthenticationPrincipal CurrentUser me,
            @RequestParam(required = false) ClaimStatus status,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) BigDecimal minAmount,
            @RequestParam(required = false) BigDecimal maxAmount,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return reports.search(me, new ReportService.SearchFilter(status, employeeId, categoryId, startDate, endDate,
                minAmount, maxAmount), page, size);
    }

    @GetMapping("/reports/totals")
    public Map<String, BigDecimal> totals(@AuthenticationPrincipal CurrentUser me, @RequestParam String groupBy,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return reports.totals(me, groupBy, startDate, endDate);
    }

    @GetMapping("/reports/unpaid")
    public ReportService.UnpaidReport unpaid(@AuthenticationPrincipal CurrentUser me,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return reports.unpaid(me, page, size);
    }
}

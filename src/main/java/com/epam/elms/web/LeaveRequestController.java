package com.epam.elms.web;

import com.epam.elms.common.Pages;
import com.epam.elms.domain.LeaveRequest;
import com.epam.elms.domain.RequestStatus;
import com.epam.elms.service.AccessService;
import com.epam.elms.service.LeaveRequestService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/leave-requests")
public class LeaveRequestController {
    private final LeaveRequestService service;
    private final AccessService access;

    public record Submission(@NotNull Long leaveTypeId, @NotNull LocalDate startDate, @NotNull LocalDate endDate,
                             @NotBlank @Size(max = 500) String reason) {
    }

    public record Decision(@Size(max = 500) String comment) {
    }

    public LeaveRequestController(LeaveRequestService service, AccessService access) {
        this.service = service;
        this.access = access;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LeaveRequest submit(@Valid @RequestBody Submission body) {
        return service.submit(body.leaveTypeId(), body.startDate(), body.endDate(), body.reason());
    }

    @GetMapping("/{id}")
    public LeaveRequest get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('MANAGER','HR_ADMIN')")
    public LeaveRequest approve(@PathVariable Long id, @Valid @RequestBody(required = false) Decision body) {
        return service.approve(id, body == null ? null : body.comment());
    }

    @PutMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('MANAGER','HR_ADMIN')")
    public LeaveRequest reject(@PathVariable Long id, @Valid @RequestBody Decision body) {
        return service.reject(id, body.comment());
    }

    @PutMapping("/{id}/cancel")
    public LeaveRequest cancel(@PathVariable Long id) {
        return service.cancel(id);
    }

    @GetMapping
    public Page<LeaveRequest> list(@RequestParam(required = false) Long employeeId,
                                   @RequestParam(required = false) RequestStatus status,
                                   @RequestParam(required = false) LocalDate startDate,
                                   @RequestParam(required = false) LocalDate endDate,
                                   @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "20") int size) {
        return service.search(new LeaveRequestService.Filter(employeeId, null, null, status, startDate, endDate),
                access.visibleIds(true), Pages.of(page, size));
    }
}

package com.epam.erms.web;

import com.epam.erms.common.PageResponse;
import com.epam.erms.domain.Claim;
import com.epam.erms.security.CurrentUser;
import com.epam.erms.service.ApprovalService;
import com.epam.erms.service.ApprovalService.Decision;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/approvals")
public class ApprovalController {
    public record DecisionRequest(@Size(max = 2000) String comment) {
    }

    private final ApprovalService approvals;

    public ApprovalController(ApprovalService approvals) {
        this.approvals = approvals;
    }

    @GetMapping("/pending")
    public PageResponse<Claim> pending(@AuthenticationPrincipal CurrentUser me,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return approvals.pending(me, page, size);
    }

    @PostMapping("/{claimId}/approve")
    public Claim approve(@AuthenticationPrincipal CurrentUser me, @PathVariable Long claimId,
            @Valid @RequestBody(required = false) DecisionRequest request) {
        return approvals.decide(me, claimId, Decision.APPROVE, comment(request));
    }

    @PostMapping("/{claimId}/reject")
    public Claim reject(@AuthenticationPrincipal CurrentUser me, @PathVariable Long claimId,
            @Valid @RequestBody(required = false) DecisionRequest request) {
        return approvals.decide(me, claimId, Decision.REJECT, comment(request));
    }

    @PostMapping("/{claimId}/send-back")
    public Claim sendBack(@AuthenticationPrincipal CurrentUser me, @PathVariable Long claimId,
            @Valid @RequestBody(required = false) DecisionRequest request) {
        return approvals.decide(me, claimId, Decision.SEND_BACK, comment(request));
    }

    private static String comment(DecisionRequest request) {
        return request == null ? null : request.comment();
    }
}

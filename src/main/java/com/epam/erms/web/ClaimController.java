package com.epam.erms.web;

import com.epam.erms.domain.Claim;
import com.epam.erms.domain.LineItem;
import com.epam.erms.security.CurrentUser;
import com.epam.erms.service.ClaimService;
import com.epam.erms.service.ClaimService.ClaimDetail;
import com.epam.erms.service.ClaimService.ClaimRequest;
import com.epam.erms.service.ClaimService.LineItemRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {
    private final ClaimService claims;

    public ClaimController(ClaimService claims) {
        this.claims = claims;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Claim create(@AuthenticationPrincipal CurrentUser me, @Valid @RequestBody ClaimRequest request) {
        return claims.create(me, request);
    }

    @GetMapping("/{id}")
    public ClaimDetail get(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id) {
        return claims.get(me, id);
    }

    @PutMapping("/{id}")
    public Claim update(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id,
            @Valid @RequestBody ClaimRequest request) {
        return claims.update(me, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id) {
        claims.cancel(me, id);
    }

    @PostMapping("/{id}/line-items")
    @ResponseStatus(HttpStatus.CREATED)
    public LineItem addItem(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id,
            @Valid @RequestBody LineItemRequest request) {
        return claims.addItem(me, id, request);
    }

    @PutMapping("/{id}/line-items/{itemId}")
    public LineItem updateItem(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id,
            @PathVariable Long itemId, @Valid @RequestBody LineItemRequest request) {
        return claims.updateItem(me, id, itemId, request);
    }

    @DeleteMapping("/{id}/line-items/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id, @PathVariable Long itemId) {
        claims.removeItem(me, id, itemId);
    }

    @PostMapping("/{id}/submit")
    public Claim submit(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id) {
        return claims.submit(me, id);
    }

    @PostMapping("/{id}/withdraw")
    public Claim withdraw(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id) {
        return claims.withdraw(me, id);
    }
}

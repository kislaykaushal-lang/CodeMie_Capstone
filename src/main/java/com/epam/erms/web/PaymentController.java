package com.epam.erms.web;

import com.epam.erms.domain.Payment;
import com.epam.erms.security.CurrentUser;
import com.epam.erms.service.PaymentService;
import com.epam.erms.service.PaymentService.PaymentRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService payments;

    public PaymentController(PaymentService payments) {
        this.payments = payments;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Payment record(@AuthenticationPrincipal CurrentUser me, @Valid @RequestBody PaymentRequest request) {
        return payments.record(me, request);
    }
}

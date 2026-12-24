package com.epam.erms.web;

import com.epam.erms.domain.Category;
import com.epam.erms.domain.PolicyConfig;
import com.epam.erms.security.CurrentUser;
import com.epam.erms.service.PolicyService;
import com.epam.erms.service.PolicyService.CategoryRequest;
import com.epam.erms.service.PolicyService.ConfigRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class PolicyController {
    private final PolicyService policy;

    public PolicyController(PolicyService policy) {
        this.policy = policy;
    }

    @GetMapping("/categories")
    public List<Category> categories() {
        return policy.list();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public Category create(@AuthenticationPrincipal CurrentUser me, @Valid @RequestBody CategoryRequest request) {
        return policy.create(me, request);
    }

    @PutMapping("/categories/{id}")
    public Category update(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id,
            @Valid @RequestBody CategoryRequest request) {
        return policy.update(me, id, request);
    }

    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id) {
        policy.delete(me, id);
    }

    @GetMapping("/policy")
    public PolicyConfig config() {
        return policy.config();
    }

    @PutMapping("/policy")
    public PolicyConfig updateConfig(@AuthenticationPrincipal CurrentUser me,
            @Valid @RequestBody ConfigRequest request) {
        return policy.updateConfig(me, request);
    }
}

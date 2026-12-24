package com.epam.elms.web;

import com.epam.elms.domain.Employee;
import com.epam.elms.service.AccessService;
import com.epam.elms.service.AuthService;
import com.epam.elms.service.EmployeeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    private final AccessService access;
    private final EmployeeService employees;

    public record Login(@NotBlank String email, @NotBlank String password) {
    }

    public AuthController(AuthService auth, AccessService access, EmployeeService employees) {
        this.auth = auth;
        this.access = access;
        this.employees = employees;
    }

    @PostMapping("/login")
    public AuthService.LoginResult login(@Valid @RequestBody Login body) {
        return auth.login(body.email(), body.password());
    }

    @PostMapping("/logout")
    public Map<String, String> logout(@RequestHeader("Authorization") String header) {
        auth.logout(header.substring(7));
        return Map.of("message", "Logged out");
    }

    @GetMapping("/me")
    public Employee me() {
        return employees.get(access.user().id());
    }
}

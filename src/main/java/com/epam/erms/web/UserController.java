package com.epam.erms.web;

import com.epam.erms.common.PageResponse;
import com.epam.erms.security.CurrentUser;
import com.epam.erms.service.UserService;
import com.epam.erms.service.UserService.UserRequest;
import com.epam.erms.service.UserService.UserView;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService users;

    public UserController(UserService users) {
        this.users = users;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserView create(@AuthenticationPrincipal CurrentUser me, @Valid @RequestBody UserRequest request) {
        return users.create(me, request);
    }

    @PutMapping("/{id}")
    public UserView update(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id,
            @Valid @RequestBody UserRequest request) {
        return users.update(me, id, request);
    }

    @PostMapping("/{id}/deactivate")
    public UserView deactivate(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id) {
        return users.deactivate(me, id);
    }

    @GetMapping
    public PageResponse<UserView> list(@AuthenticationPrincipal CurrentUser me,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return users.list(me, page, size);
    }
}

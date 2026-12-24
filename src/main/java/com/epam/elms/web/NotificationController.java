package com.epam.elms.web;

import com.epam.elms.common.Pages;
import com.epam.elms.domain.Notification;
import com.epam.elms.service.AccessService;
import com.epam.elms.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService service;
    private final AccessService access;

    public NotificationController(NotificationService service, AccessService access) {
        this.service = service;
        this.access = access;
    }

    @GetMapping
    public Page<Notification> list(@RequestParam(required = false) Boolean isRead,
                                   @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "20") int size) {
        return service.list(access.user().id(), isRead, Pages.of(page, size));
    }

    @PutMapping("/{id}/read")
    public Notification read(@PathVariable Long id) {
        return service.markRead(id, access.user().id());
    }
}

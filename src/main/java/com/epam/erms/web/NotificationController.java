package com.epam.erms.web;

import com.epam.erms.common.PageResponse;
import com.epam.erms.domain.Notification;
import com.epam.erms.security.CurrentUser;
import com.epam.erms.service.NotificationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notifications;

    public NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    public PageResponse<Notification> list(@AuthenticationPrincipal CurrentUser me,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return notifications.list(me, page, size);
    }

    @PostMapping("/{id}/read")
    public Notification read(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id) {
        return notifications.markRead(me, id);
    }
}

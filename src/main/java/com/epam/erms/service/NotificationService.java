package com.epam.erms.service;

import com.epam.erms.common.ApiException;
import com.epam.erms.common.PageResponse;
import com.epam.erms.domain.Claim;
import com.epam.erms.domain.Notification;
import com.epam.erms.repository.NotificationRepository;
import com.epam.erms.security.CurrentUser;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class NotificationService {
    private final NotificationRepository notifications;
    private final Clock clock;

    public NotificationService(NotificationRepository notifications, Clock clock) {
        this.notifications = notifications;
        this.clock = clock;
    }

    public void notify(Long recipientId, Claim claim, String event) {
        if (recipientId == null) {
            return;
        }
        Notification n = new Notification();
        n.recipientId = recipientId;
        n.message = "Claim " + claim.reference + ": " + event;
        n.claimReference = claim.reference;
        n.claimStatus = claim.status.name();
        n.createdAt = clock.instant();
        notifications.save(n);
    }

    @Transactional(readOnly = true)
    public PageResponse<Notification> list(CurrentUser me, int page, int size) {
        return PageResponse.of(notifications.findByRecipientId(me.id(), PageResponse.request(page, size)), n -> n);
    }

    public Notification markRead(CurrentUser me, Long id) {
        Notification n = notifications.findById(id).orElseThrow(() -> ApiException.notFound("Notification"));
        if (!n.recipientId.equals(me.id())) {
            throw ApiException.forbidden();
        }
        n.isRead = true;
        return n;
    }
}

package com.epam.elms.service;

import com.epam.elms.common.ApiException;
import com.epam.elms.domain.Employee;
import com.epam.elms.domain.Notification;
import com.epam.elms.domain.Role;
import com.epam.elms.repository.EmployeeRepository;
import com.epam.elms.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.LinkedHashSet;
import java.util.Set;

@Service
@EnableAsync
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notifications;
    private final EmployeeRepository employees;
    private final TransactionTemplate transaction;

    public NotificationService(NotificationRepository notifications, EmployeeRepository employees,
                               PlatformTransactionManager transactionManager) {
        this.notifications = notifications;
        this.employees = employees;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    /** Runs only after the leave action commits, so a failure here cannot roll it back. */
    @Async
    @TransactionalEventListener
    public void on(LeaveEvent event) {
        try {
            transaction.executeWithoutResult(status -> record(event));
        } catch (RuntimeException e) {
            log.error("Notification recording failed for request {} event {}: {}",
                    event.requestId(), event.type(), e.getClass().getSimpleName());
        }
    }

    void record(LeaveEvent event) {
        Set<Long> recipients = new LinkedHashSet<>();
        if (event.notifyEmployee()) {
            recipients.add(event.employeeId());
        }
        if (event.notifyManager()) {
            Long managerId = employees.findById(event.employeeId()).map(e -> e.managerId).orElse(null);
            boolean activeManager = managerId != null
                    && employees.findById(managerId).map(m -> m.active).orElse(false);
            if (activeManager) {
                recipients.add(managerId);
            } else {
                for (Employee hr : employees.findByRoleAndActiveTrue(Role.HR_ADMIN)) {
                    recipients.add(hr.id);
                }
            }
        }
        for (Long recipient : recipients) {
            Notification n = new Notification();
            n.recipientId = recipient;
            n.leaveRequestId = event.requestId();
            n.eventType = event.type();
            n.message = "Leave request " + event.requestId() + ": " + event.type();
            notifications.save(n);
        }
    }

    @Transactional(readOnly = true)
    public Page<Notification> list(Long recipientId, Boolean read, Pageable pageable) {
        return read == null ? notifications.findByRecipientId(recipientId, pageable)
                : notifications.findByRecipientIdAndRead(recipientId, read, pageable);
    }

    @Transactional
    public Notification markRead(Long id, Long recipientId) {
        Notification n = notifications.findById(id)
                .filter(found -> found.recipientId.equals(recipientId))
                .orElseThrow(() -> ApiException.notFound("Notification"));
        n.read = true;
        return n;
    }
}

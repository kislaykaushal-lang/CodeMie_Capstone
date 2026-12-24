package com.epam.elms.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "notification")
public class Notification extends BaseEntity {
    public Long recipientId;
    public Long leaveRequestId;
    public String eventType;
    public String message;
    @Column(name = "is_read")
    public boolean read;
}

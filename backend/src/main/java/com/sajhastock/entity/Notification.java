package com.sajhastock.entity;

import com.sajhastock.enums.NotificationType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A notification delivered to a user. Channel is simulated (WhatsApp/voice) — the record is
 * persisted and surfaced in-app; a real deployment would fan these out via the WhatsApp
 * Business API / FCM.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "notifications")
public class Notification extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationType type;

    @Column(nullable = false, length = 500)
    private String message;

    /** Simulated delivery channel label (e.g. "WhatsApp", "Voice", "SMS"). */
    @Column(length = 20)
    private String channel = "WhatsApp";

    private boolean read = false;

    /** Optional in-app deep link (e.g. "/pools/12"). */
    private String link;

    public Notification(User user, NotificationType type, String message, String link) {
        this.user = user;
        this.type = type;
        this.message = message;
        this.link = link;
    }
}

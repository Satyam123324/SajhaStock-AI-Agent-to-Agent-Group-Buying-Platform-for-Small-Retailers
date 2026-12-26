package com.sajhastock.service;

import com.sajhastock.dto.CommonDtos.NotificationDto;
import com.sajhastock.entity.Notification;
import com.sajhastock.entity.User;
import com.sajhastock.enums.NotificationType;
import com.sajhastock.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Persists and serves notifications. Channel delivery (WhatsApp Business API / voice / SMS) is
 * simulated here — every notification is stored and surfaced in-app, and the {@code channel} field
 * records how it would have been sent. A production build fans these out to the real providers.
 */
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.context.ApplicationEventPublisher events;
    public record Changed(Long owner) {}

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public Notification notify(User user, NotificationType type, String message, String link) {
        if (user == null) return null;
        Notification n = new Notification(user, type, message, link);
        n.setChannel(channelFor(type));
        var saved = notificationRepository.save(n);
        events.publishEvent(new Changed(user.getId()));
        return saved;
    }

    @Transactional
    public Notification notify(User user, NotificationType type, String message) {
        return notify(user, type, message, null);
    }

    private String channelFor(NotificationType type) {
        return switch (type) {
            case PAYMENT_REMINDER -> "WhatsApp";
            case DELIVERY_ALERT -> "Voice";
            case TRUST_SCORE_CHANGE -> "WhatsApp";
            default -> "WhatsApp";
        };
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> list(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markRead(Long userId, Long notificationId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            if (n.getUser().getId().equals(userId)) {
                n.setRead(true);
                notificationRepository.save(n);
            }
        });
    }

    @Transactional
    public void markAllRead(Long userId) {
        List<Notification> all = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        all.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(all);
    }

    private NotificationDto toDto(Notification n) {
        return new NotificationDto(n.getId(), n.getType().name(), n.getMessage(),
                n.getChannel(), n.isRead(), n.getLink(), n.getCreatedAt());
    }
}

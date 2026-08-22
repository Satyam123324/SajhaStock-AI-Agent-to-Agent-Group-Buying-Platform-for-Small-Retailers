package com.sajhastock.controller;

import com.sajhastock.dto.CommonDtos.NotificationDto;
import com.sajhastock.security.AppUserDetails;
import com.sajhastock.service.NotificationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<NotificationDto> list(@AuthenticationPrincipal AppUserDetails me) {
        return notificationService.list(me.getUser().getId());
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(@AuthenticationPrincipal AppUserDetails me) {
        return Map.of("count", notificationService.unreadCount(me.getUser().getId()));
    }

    @PostMapping("/{id}/read")
    public void markRead(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id) {
        notificationService.markRead(me.getUser().getId(), id);
    }

    @PostMapping("/read-all")
    public void markAllRead(@AuthenticationPrincipal AppUserDetails me) {
        notificationService.markAllRead(me.getUser().getId());
    }
}

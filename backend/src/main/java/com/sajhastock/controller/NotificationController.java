package com.sajhastock.controller;

import com.sajhastock.dto.CommonDtos.NotificationDto;
import com.sajhastock.security.AppUserDetails;
import com.sajhastock.service.NotificationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.transaction.event.TransactionalEventListener;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final Map<SseEmitter, Long> streams = new ConcurrentHashMap<>();

    @GetMapping(value="/stream",produces="text/event-stream")
    public SseEmitter subscribe(@AuthenticationPrincipal AppUserDetails me) throws java.io.IOException {
        var stream = new SseEmitter(55000L);
        streams.put(stream,me.getUser().getId());
        stream.onCompletion(()->streams.remove(stream));
        stream.onTimeout(stream::complete);
        stream.onError(error->streams.remove(stream));
        stream.send("ready");
        return stream;
    }

    @TransactionalEventListener
    public void changed(NotificationService.Changed change) {
        streams.forEach((stream,owner)->{
            if (owner.equals(change.owner())) {
                try { stream.send("refresh"); }
                catch(Exception closed) { streams.remove(stream); }
            }
        });
    }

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

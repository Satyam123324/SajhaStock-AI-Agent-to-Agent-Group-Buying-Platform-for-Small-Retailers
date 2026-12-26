package com.sajhastock.controller;

import com.sajhastock.dto.OrderDtos.*;
import com.sajhastock.security.AppUserDetails;
import com.sajhastock.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
@PreAuthorize("hasRole('SHOP_OWNER')")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public List<OrderDto> myOrders(@AuthenticationPrincipal AppUserDetails me) {
        return orderService.listForShop(me.getUser().getId());
    }

    @GetMapping("/{id}")
    public OrderDto get(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id) {
        return orderService.get(me.getUser().getId(), id);
    }

    @PostMapping("/text")
    public OrderDto createText(@AuthenticationPrincipal AppUserDetails me,
                              @Valid @RequestBody CreateOrderRequest req) {
        return orderService.createFromText(me.getUser().getId(), req);
    }

    /** Preview how a voice/vernacular transcript will be parsed, before committing. */
    @PostMapping("/voice/preview")
    public VoiceParseResponse previewVoice(@Valid @RequestBody VoiceOrderRequest req) {
        return orderService.previewVoice(req);
    }

    @PostMapping("/voice")
    public List<OrderDto> createVoice(@AuthenticationPrincipal AppUserDetails me,
                                     @Valid @RequestBody VoiceOrderRequest req) {
        return orderService.createFromVoice(me.getUser().getId(), req);
    }

    @PatchMapping("/{id}/quantity")
    public OrderDto updateQuantity(@AuthenticationPrincipal AppUserDetails me,
                                  @PathVariable Long id, @RequestBody Map<String, Double> body) {
        return orderService.updateQuantity(me.getUser().getId(), id, body.getOrDefault("quantity", 0.0));
    }

    @PostMapping("/{id}/cancel")
    public OrderDto cancel(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id) {
        return orderService.cancel(me.getUser().getId(), id);
    }

    // ---- Recurring templates ----

    @GetMapping("/templates")
    public List<TemplateDto> templates(@AuthenticationPrincipal AppUserDetails me) {
        return orderService.listTemplates(me.getUser().getId());
    }

    @PostMapping("/templates")
    public TemplateDto createTemplate(@AuthenticationPrincipal AppUserDetails me,
                                     @Valid @RequestBody CreateTemplateRequest req) {
        return orderService.createTemplate(me.getUser().getId(), req);
    }

    @PostMapping("/templates/{id}/run")
    public OrderDto runTemplate(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id) {
        return orderService.runTemplate(me.getUser().getId(), id);
    }
}

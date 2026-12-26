package com.sajhastock.controller;

import com.sajhastock.dto.CommonDtos.DeliveryDto;
import com.sajhastock.security.AppUserDetails;
import com.sajhastock.service.DeliveryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/deliveries")
public class DeliveryController {

    private final DeliveryService deliveryService;

    public DeliveryController(DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @PostMapping("/pool/{poolId}/schedule")
    @PreAuthorize("hasAnyRole('ADMIN','WHOLESALER')")
    public DeliveryDto schedule(@PathVariable Long poolId) {
        return deliveryService.scheduleForPool(poolId);
    }

    @PostMapping("/{deliveryId}/assign/{partnerUserId}")
    @PreAuthorize("hasRole('ADMIN')")
    public DeliveryDto assign(@PathVariable Long deliveryId, @PathVariable Long partnerUserId) {
        return deliveryService.assignPartner(deliveryId, partnerUserId);
    }

    @PatchMapping("/{deliveryId}/status")
    @PreAuthorize("hasAnyRole('ADMIN','DELIVERY_PARTNER')")
    public DeliveryDto updateStatus(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long deliveryId, @RequestBody Map<String, String> body) {
        return deliveryService.updateStatus(me.getUser(),deliveryId, body.get("status"),
                body.get("proofRef"), body.get("notes"));
    }

    @GetMapping("/partners")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Map<String,Object>> partners() { return deliveryService.partners(); }

    @PostMapping("/{id}/position")
    @PreAuthorize("hasRole('DELIVERY_PARTNER')")
    public void position(@AuthenticationPrincipal AppUserDetails me,@PathVariable Long id,
                         @RequestBody Map<String,Double> position) {
        deliveryService.position(me.getUser(),id,position.get("lat"),position.get("lng"));
    }

    @GetMapping("/pool/{poolId}")
    public DeliveryDto forPool(@PathVariable Long poolId) {
        return deliveryService.getForPool(poolId);
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('DELIVERY_PARTNER')")
    public List<DeliveryDto> mine(@AuthenticationPrincipal AppUserDetails me) {
        return deliveryService.listForPartner(me.getUser().getId());
    }
}

package com.sajhastock.controller;

import com.sajhastock.security.AppUserDetails;
import com.sajhastock.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
@PreAuthorize("hasRole('SHOP_OWNER')")
@RequiredArgsConstructor
public class InventoryController {
    private final InventoryService service;

    @GetMapping
    public InventoryService.Inventory list(@AuthenticationPrincipal AppUserDetails me) {
        return service.read(me.getUser().getId());
    }

    @PostMapping
    public InventoryService.Entry save(@AuthenticationPrincipal AppUserDetails me,
                                       @Valid @RequestBody InventoryService.Change change) {
        return service.recordChange(me.getUser().getId(), change);
    }
}

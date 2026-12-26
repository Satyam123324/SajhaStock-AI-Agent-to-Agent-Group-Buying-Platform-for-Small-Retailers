package com.sajhastock.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.sajhastock.security.AppUserDetails;
import com.sajhastock.service.CounterService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/counter")
@PreAuthorize("hasRole('SHOP_OWNER')")
@RequiredArgsConstructor
public class CounterController {
    private final CounterService service;

    @GetMapping
    public List<JsonNode> list(@AuthenticationPrincipal AppUserDetails me) {
        return service.list(me.getUser().getId());
    }

    @PostMapping
    public void append(@AuthenticationPrincipal AppUserDetails me, @RequestBody JsonNode body) {
        service.append(me.getUser().getId(), body);
    }
}

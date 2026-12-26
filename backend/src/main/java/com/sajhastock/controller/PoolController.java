package com.sajhastock.controller;

import com.sajhastock.dto.PoolDtos.*;
import com.sajhastock.service.NegotiationService;
import com.sajhastock.service.PoolingService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pools")
public class PoolController {

    private final PoolingService poolingService;
    private final NegotiationService negotiationService;

    public PoolController(PoolingService poolingService, NegotiationService negotiationService) {
        this.poolingService = poolingService;
        this.negotiationService = negotiationService;
    }

    @GetMapping
    public List<PoolDto> all() {
        return poolingService.listAll();
    }

    @GetMapping("/{id}")
    public PoolDto get(@PathVariable Long id) {
        return poolingService.get(id);
    }

    @GetMapping("/{id}/negotiations")
    public List<NegotiationDto> negotiations(@PathVariable Long id) {
        return negotiationService.listForPool(id);
    }

    /** Manually run the agent-to-agent negotiation for a pool (demo / admin control). */
    @PostMapping("/{id}/negotiate")
    public NegotiationResultDto negotiate(@PathVariable Long id) {
        return poolingService.forceNegotiate(id);
    }
}

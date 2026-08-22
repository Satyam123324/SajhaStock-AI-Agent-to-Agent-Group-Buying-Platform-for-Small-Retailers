package com.sajhastock.controller;

import com.sajhastock.dto.AuthDtos.UserDto;
import com.sajhastock.dto.TrustDtos.TrustDto;
import com.sajhastock.security.AppUserDetails;
import com.sajhastock.service.AuthService;
import com.sajhastock.service.TrustScoreService;
import com.sajhastock.util.ApiException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/trust")
public class TrustController {

    private final TrustScoreService trustScoreService;
    private final AuthService authService;

    public TrustController(TrustScoreService trustScoreService, AuthService authService) {
        this.trustScoreService = trustScoreService;
        this.authService = authService;
    }

    /** The authenticated shop owner's own trust profile + history. */
    @GetMapping("/me")
    public TrustDto myTrust(@AuthenticationPrincipal AppUserDetails me) {
        UserDto dto = authService.currentUser(me.getUser());
        if (dto.shopId() == null) throw ApiException.forbidden("Only shop owners have a trust score");
        return trustScoreService.getTrust(dto.shopId());
    }

    /** Any pool participant can view a shop's trust profile (visibility to pool partners). */
    @GetMapping("/{shopId}")
    public TrustDto shopTrust(@PathVariable Long shopId) {
        return trustScoreService.getTrust(shopId);
    }
}

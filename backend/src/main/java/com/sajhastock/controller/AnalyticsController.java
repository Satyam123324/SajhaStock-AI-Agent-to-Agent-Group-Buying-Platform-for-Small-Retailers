package com.sajhastock.controller;

import com.sajhastock.dto.CommonDtos.PlatformAnalyticsDto;
import com.sajhastock.dto.CommonDtos.ShopDashboardDto;
import com.sajhastock.security.AppUserDetails;
import com.sajhastock.service.AnalyticsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    /** Platform-wide analytics for the admin dashboard. */
    @GetMapping("/analytics/platform")
    @PreAuthorize("hasAnyRole('ADMIN','WHOLESALER')")
    public PlatformAnalyticsDto platform() {
        return analyticsService.platformAnalytics();
    }

    /** Per-shop dashboard summary. */
    @GetMapping("/dashboard/shop")
    @PreAuthorize("hasRole('SHOP_OWNER')")
    public ShopDashboardDto shopDashboard(@AuthenticationPrincipal AppUserDetails me) {
        return analyticsService.shopDashboard(me.getUser().getId());
    }
}

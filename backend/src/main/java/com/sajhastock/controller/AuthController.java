package com.sajhastock.controller;

import com.sajhastock.dto.AuthDtos.*;
import com.sajhastock.security.AppUserDetails;
import com.sajhastock.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        return authService.register(req);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @GetMapping("/me")
    public UserDto me(@AuthenticationPrincipal AppUserDetails principal) {
        if (principal == null) throw new com.sajhastock.util.ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "Sign in first");
        return authService.currentUser(principal.getUser());
    }
}

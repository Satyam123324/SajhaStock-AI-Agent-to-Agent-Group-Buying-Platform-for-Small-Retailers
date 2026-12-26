package com.sajhastock.controller;

import com.sajhastock.dto.AuthDtos.AuthResponse;
import com.sajhastock.service.AuthService;
import com.sajhastock.util.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth/google")
public class GoogleController {
    private final AuthService auth;
    private final String clientId;
    private final JwtDecoder decoder = NimbusJwtDecoder
            .withJwkSetUri("https://www.googleapis.com/oauth2/v3/certs").build();

    public GoogleController(AuthService auth, @Value("${GOOGLE_CLIENT_ID:}") String id) {
        this.auth = auth;
        this.clientId = id.trim();
    }

    public record Request(@NotBlank @Size(max=8192) String credential, String password,
                          @Size(max=150) String shopName, Double latitude, Double longitude) {}

    @GetMapping
    public Map<String,String> config() { return Map.of("clientId", clientId); }

    @PostMapping
    public AuthResponse login(@Valid @RequestBody Request request) {
        if (clientId.isEmpty()) throw ApiException.badRequest("Google sign-in is not configured");
        Jwt token;
        try {
            token = decoder.decode(request.credential());
        } catch (JwtException ex) {
            throw invalid();
        }
        String issuer = token.getClaimAsString("iss");
        String email = token.getClaimAsString("email");
        if (!("https://accounts.google.com".equals(issuer) || "accounts.google.com".equals(issuer))
                || token.getAudience() == null || !token.getAudience().contains(clientId)
                || (token.hasClaim("azp") && !clientId.equals(token.getClaimAsString("azp")))
                || token.getExpiresAt() == null || token.getSubject() == null || token.getSubject().isBlank()
                || !Boolean.TRUE.equals(token.getClaimAsBoolean("email_verified"))
                || email == null || email.isBlank()) throw invalid();
        String name = token.getClaimAsString("name");
        return auth.google(token.getSubject(), email.toLowerCase(Locale.ROOT),
                name == null ? email : name, request.password(), request.shopName(),
                request.latitude(), request.longitude());
    }

    private ApiException invalid() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Google sign-in failed. Please try again.");
    }
}

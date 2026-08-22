package com.sajhastock.dto;

import com.sajhastock.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Authentication request/response payloads.
 */
public class AuthDtos {

    public record RegisterRequest(
            @Email @NotBlank String email,
            @NotBlank @Size(min = 6, message = "Password must be at least 6 characters") String password,
            @NotBlank String fullName,
            String phone,
            @NotNull Role role,
            // Shop-owner fields (required when role = SHOP_OWNER)
            String shopName,
            String city,
            String address,
            String pincode,
            Double latitude,
            Double longitude,
            String interests,
            // Wholesaler fields (required when role = WHOLESALER)
            String businessName
    ) {}

    public record LoginRequest(
            @Email @NotBlank String email,
            @NotBlank String password
    ) {}

    public record UserDto(
            Long id,
            String email,
            String fullName,
            String phone,
            Role role,
            Long shopId,
            Long wholesalerId
    ) {}

    public record AuthResponse(
            String token,
            long expiresInMs,
            UserDto user
    ) {}
}

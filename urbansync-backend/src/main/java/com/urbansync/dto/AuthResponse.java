package com.urbansync.dto;

public record AuthResponse(
        String token,
        String accessToken,
        String tokenType,
        long expiresIn,
        UserResponse user,
        String message
) {}

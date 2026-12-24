package com.wegrow.hr_management.dto.response;

public record AuthResponse(
        String token,
        String type,
        long expiresIn,
        String role
) {}
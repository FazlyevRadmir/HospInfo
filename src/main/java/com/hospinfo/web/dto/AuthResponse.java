package com.hospinfo.web.dto;

public record AuthResponse(
        Long id,
        String fullName,
        String contact,
        String role,
        String token
) {}
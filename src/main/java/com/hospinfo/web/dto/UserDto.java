package com.hospinfo.web.dto;

public record UserDto(
        Long id,
        String fullName,
        String contact,
        String role,
        boolean enabled
) {}
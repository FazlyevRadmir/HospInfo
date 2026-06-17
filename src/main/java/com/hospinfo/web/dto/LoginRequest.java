package com.hospinfo.web.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank String contact,
        @NotBlank String password
) {}
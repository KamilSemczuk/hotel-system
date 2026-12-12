package com.example.backend_spring.dto;

import jakarta.validation.constraints.NotBlank;

public record AmenityRequest(
        @NotBlank String name
) {
}

package com.example.backend_spring.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CategoryRequest(
        @NotBlank String name,
        String description,
        @Positive int capacity,
        @NotNull @Positive BigDecimal basePrice
) {
}

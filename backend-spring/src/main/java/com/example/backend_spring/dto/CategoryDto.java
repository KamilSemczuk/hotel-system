package com.example.backend_spring.dto;

import java.math.BigDecimal;

// Budowany przez CategoryMapper
public record CategoryDto(
        Long id,
        String name,
        String description,
        int capacity,
        BigDecimal basePrice
) {
}

package com.example.backend_spring.dto;

import java.math.BigDecimal;
import java.util.List;

// Budowany przez RoomMapper
public record RoomDto(
        Long id,
        String number,
        int floor,
        String category,
        int capacity,
        BigDecimal basePrice,
        List<String> amenities,
        BigDecimal totalPrice   // cena za pobyt (tylko w /available), wyliczona przez .NET
) {
}

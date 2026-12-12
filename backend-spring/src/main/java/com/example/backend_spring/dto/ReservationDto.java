package com.example.backend_spring.dto;

import com.example.backend_spring.model.ReservationStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

// Budowany przez ReservationMapper
public record ReservationDto(
        Long id,
        Long roomId,
        String roomNumber,
        String category,
        Long guestId,
        String guestName,
        String guestEmail,
        LocalDate checkIn,
        LocalDate checkOut,
        long nights,
        ReservationStatus status,
        BigDecimal totalPrice,
        LocalDateTime createdAt
) {
}

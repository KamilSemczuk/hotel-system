package com.example.backend_spring.dto;

// Kto jest zalogowany – front na tej podstawie wybiera, co pokazać
public record CurrentUserDto(
        String username,
        String role   // RECEPTION albo MANAGER
) {
}

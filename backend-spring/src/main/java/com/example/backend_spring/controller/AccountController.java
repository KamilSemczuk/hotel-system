package com.example.backend_spring.controller;

import com.example.backend_spring.dto.CurrentUserDto;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AccountController {

    // GET /api/me – front sprawdza tym login i hasło (zły login → 401)
    @GetMapping("/me")
    public CurrentUserDto me(Authentication auth) {
        String role = auth.getAuthorities().stream()
                .map(a -> a.getAuthority().replace("ROLE_", ""))
                .findFirst()
                .orElse("");
        return new CurrentUserDto(auth.getName(), role);
    }
}

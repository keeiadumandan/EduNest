package com.csit321g4.triplek.eduNest.controller;

import com.csit321g4.triplek.eduNest.dto.AuthResponse;
import com.csit321g4.triplek.eduNest.dto.LoginRequest;
import com.csit321g4.triplek.eduNest.dto.RegisterRequest;
import com.csit321g4.triplek.eduNest.service.AuthService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public AuthResponse register(@RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody LoginRequest request) {
        return authService.login(request);
    }
}

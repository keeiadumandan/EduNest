package com.csit321g4.triplek.eduNest.dto;

public record AuthResponse(String token, String tokenType, UserResponse user) {
}

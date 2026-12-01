package com.csit321g4.triplek.eduNest.dto;

import com.csit321g4.triplek.eduNest.entity.UserRole;

public record RegisterRequest(
        String email,
        String password,
        String firstName,
        String lastName,
        UserRole role
) {
}

package com.csit321g4.triplek.eduNest.dto;

import com.csit321g4.triplek.eduNest.entity.UserRole;

public record UserResponse(
        Integer id,
        String firstName,
        String lastName,
        String email,
        UserRole role
) {
}

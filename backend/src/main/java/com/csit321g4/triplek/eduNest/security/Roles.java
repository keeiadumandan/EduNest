package com.csit321g4.triplek.eduNest.security;

import com.csit321g4.triplek.eduNest.entity.UserRole;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class Roles {

    private Roles() {
    }

    public static UserRole of(StudentPrincipal principal) {
        if (principal.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_OWNER"))) {
            return UserRole.OWNER;
        }
        if (principal.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_STUDENT"))) {
            return UserRole.STUDENT;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account role is not supported");
    }
}

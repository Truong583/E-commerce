package com.myapp.myapp.dto.auth;

import com.myapp.myapp.model.UserRole;

public record AuthUserResponse(
        Long id,
        String email,
        String firstName,
        String lastName,
        UserRole role
) {
}


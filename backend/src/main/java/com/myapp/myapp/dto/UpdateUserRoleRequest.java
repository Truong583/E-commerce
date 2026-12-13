package com.myapp.myapp.dto;

import com.myapp.myapp.model.UserRole;
import jakarta.validation.constraints.NotNull;

public record UpdateUserRoleRequest(
        @NotNull(message = "Vai trò không được để trống")
        UserRole role,

        Boolean active
) {
}


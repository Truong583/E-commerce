package com.myapp.myapp.dto;

import java.time.Instant;

import com.myapp.myapp.model.UserRole;
import lombok.Data;

@Data
public class UserResponse {

    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private UserRole role;
    private boolean active;
    private Instant createdAt;
}

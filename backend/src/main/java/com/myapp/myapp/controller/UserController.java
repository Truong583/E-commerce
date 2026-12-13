package com.myapp.myapp.controller;

import com.myapp.myapp.dto.UpdateProfileRequest;
import com.myapp.myapp.dto.UserResponse;
import com.myapp.myapp.exception.UnauthorizedException;
import com.myapp.myapp.security.AuthenticatedUser;
import com.myapp.myapp.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getMyProfile(
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        if (currentUser == null) {
            throw new UnauthorizedException("Vui lòng đăng nhập để tiếp tục");
        }
        return ResponseEntity.ok(userService.getProfile(currentUser.getId()));
    }

    @PutMapping("/me")
    public ResponseEntity<UserResponse> updateMyProfile(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody UpdateProfileRequest request) {
        if (currentUser == null) {
            throw new UnauthorizedException("Vui lòng đăng nhập để tiếp tục");
        }
        return ResponseEntity.ok(userService.updateProfile(currentUser.getId(), request));
    }
}

package com.myapp.myapp.controller;

import java.util.List;
import java.util.Map;

import com.myapp.myapp.dto.AddressRequest;
import com.myapp.myapp.dto.AddressResponse;
import com.myapp.myapp.security.AuthenticatedUser;
import com.myapp.myapp.service.AddressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @GetMapping("/api/users/me/addresses")
    public ResponseEntity<List<AddressResponse>> getMyAddresses(
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return ResponseEntity.ok(addressService.getMyAddresses(currentUser));
    }

    @PostMapping("/api/users/me/addresses")
    public ResponseEntity<AddressResponse> createMyAddress(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody AddressRequest request) {
        AddressResponse created = addressService.createMyAddress(currentUser, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/api/addresses/{id}")
    public ResponseEntity<AddressResponse> getAddressById(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        return ResponseEntity.ok(addressService.getAddressById(currentUser, id));
    }

    @DeleteMapping("/api/addresses/{id}")
    public ResponseEntity<Map<String, String>> deleteAddress(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        addressService.deleteAddress(currentUser, id);
        return ResponseEntity.ok(Map.of("message", "Xóa địa chỉ thành công"));
    }
}


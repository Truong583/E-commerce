package com.myapp.myapp.dto;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonProperty;

public record AddressResponse(
        Long id,
        Long userId,
        String fullName,
        String street,
        String city,
        String postalCode,
        String country,
        @JsonProperty("isDefault")
        boolean isDefault,
        Instant createdAt
) {
}


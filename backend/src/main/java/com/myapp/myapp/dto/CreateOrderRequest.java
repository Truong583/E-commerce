package com.myapp.myapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateOrderRequest(
        @NotNull(message = "shippingAddressId không được để trống")
        Long shippingAddressId,

        @NotBlank(message = "Phương thức thanh toán không được để trống")
        @Size(max = 50, message = "Phương thức thanh toán tối đa 50 ký tự")
        String paymentMethod
) {
}


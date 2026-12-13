package com.myapp.myapp.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PaymentWebhookRequest(
        @NotBlank(message = "eventId không được để trống")
        @Size(max = 128, message = "eventId tối đa 128 ký tự")
        String eventId,

        @NotNull(message = "orderId không được để trống")
        Long orderId,

        @NotBlank(message = "provider không được để trống")
        @Size(max = 32, message = "provider tối đa 32 ký tự")
        String provider,

        @NotNull(message = "amount không được để trống")
        @DecimalMin(value = "0.00", inclusive = true, message = "amount không được âm")
        BigDecimal amount,

        @NotBlank(message = "paymentStatus không được để trống")
        String paymentStatus
) {
}


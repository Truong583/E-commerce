package com.myapp.myapp.dto;

public record PaymentWebhookResponse(
        String eventId,
        Long orderId,
        String status,
        boolean duplicate,
        boolean orderPaid,
        String message
) {
}


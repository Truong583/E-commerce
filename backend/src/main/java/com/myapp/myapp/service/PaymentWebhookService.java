package com.myapp.myapp.service;

import java.util.Optional;
import java.util.Set;

import com.myapp.myapp.dto.PaymentWebhookRequest;
import com.myapp.myapp.dto.PaymentWebhookResponse;
import com.myapp.myapp.exception.BadRequestException;
import com.myapp.myapp.model.PaymentEvent;
import com.myapp.myapp.model.PaymentEventStatus;
import com.myapp.myapp.repository.PaymentEventRepository;
import com.myapp.myapp.security.WebhookSignatureVerifier;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class PaymentWebhookService {

    private final WebhookSignatureVerifier signatureVerifier;
    private final PaymentWebhookProcessor processor;
    private final PaymentEventRepository paymentEventRepository;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public PaymentWebhookResponse handleWebhook(String rawBody, String signatureHeader) {
        signatureVerifier.verify(rawBody, signatureHeader);

        PaymentWebhookRequest request;
        try {
            request = objectMapper.readValue(rawBody, PaymentWebhookRequest.class);
        } catch (JacksonException ex) {
            throw new BadRequestException("Dữ liệu JSON webhook không hợp lệ");
        }

        Set<ConstraintViolation<PaymentWebhookRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            String message = violations.iterator().next().getMessage();
            throw new BadRequestException(message);
        }

        try {
            return processor.processOnce(request);
        } catch (DataIntegrityViolationException ex) {
            Optional<PaymentEvent> existing = paymentEventRepository.findByEventId(request.eventId().trim());
            if (existing.isPresent()) {
                PaymentEvent event = existing.get();
                boolean paid = event.getStatus() == PaymentEventStatus.PROCESSED
                        || event.getStatus() == PaymentEventStatus.IGNORED;
                return new PaymentWebhookResponse(
                        event.getEventId(),
                        request.orderId(),
                        event.getStatus().name(),
                        true,
                        paid,
                        "Sự kiện thanh toán đã được xử lý trước đó");
            }
            throw ex;
        }
    }
}

package com.myapp.myapp.service;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import com.myapp.myapp.dto.PaymentWebhookRequest;
import com.myapp.myapp.dto.PaymentWebhookResponse;
import com.myapp.myapp.exception.BadRequestException;
import com.myapp.myapp.exception.ConflictException;
import com.myapp.myapp.exception.ResourceNotFoundException;
import com.myapp.myapp.model.Order;
import com.myapp.myapp.model.OrderStatus;
import com.myapp.myapp.model.PaymentEvent;
import com.myapp.myapp.model.PaymentEventStatus;
import com.myapp.myapp.repository.OrderRepository;
import com.myapp.myapp.repository.PaymentEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentWebhookProcessor {

    private final OrderRepository orderRepository;
    private final PaymentEventRepository paymentEventRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public PaymentWebhookResponse processOnce(PaymentWebhookRequest request) {
        Order order = orderRepository.findByIdForUpdate(request.orderId())
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại"));

        Optional<PaymentEvent> existingOpt = paymentEventRepository.findByEventId(request.eventId());
        if (existingOpt.isPresent()) {
            PaymentEvent existing = existingOpt.get();
            return new PaymentWebhookResponse(
                    existing.getEventId(),
                    order.getId(),
                    existing.getStatus().name(),
                    true,
                    order.isPaid(),
                    "Sự kiện thanh toán đã được xử lý trước đó");
        }

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new ConflictException("Không thể xử lý webhook thanh toán cho đơn hàng đã hủy");
        }

        boolean succeeded = "SUCCEEDED".equalsIgnoreCase(request.paymentStatus().trim());
        if (succeeded && request.amount().compareTo(order.getTotalPrice()) != 0) {
            throw new BadRequestException("Số tiền webhook không khớp với tổng tiền đơn hàng");
        }

        PaymentEventStatus eventStatus;
        if (!succeeded) {
            eventStatus = PaymentEventStatus.FAILED;
        } else if (order.isPaid()) {
            eventStatus = PaymentEventStatus.IGNORED;
        } else {
            eventStatus = PaymentEventStatus.PROCESSED;
        }

        PaymentEvent event = new PaymentEvent();
        event.setEventId(request.eventId().trim());
        event.setOrder(order);
        event.setProvider(request.provider().trim().toUpperCase(Locale.ROOT));
        event.setAmount(request.amount());
        event.setStatus(eventStatus);
        paymentEventRepository.saveAndFlush(event);

        if (eventStatus == PaymentEventStatus.PROCESSED) {
            order.setPaid(true);
            order.setPaidAt(Instant.now());
            orderRepository.save(order);

            auditLogService.record(
                    order.getUser(),
                    "ORDER_PAID_WEBHOOK",
                    "ORDER",
                    order.getId().toString(),
                    Map.of(
                            "eventId", event.getEventId(),
                            "provider", event.getProvider(),
                            "amount", event.getAmount()));
        }

        return new PaymentWebhookResponse(
                event.getEventId(),
                order.getId(),
                event.getStatus().name(),
                false,
                order.isPaid(),
                "Xử lý webhook thanh toán thành công");
    }
}


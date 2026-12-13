package com.myapp.myapp.service;

import com.myapp.myapp.exception.ConflictException;
import com.myapp.myapp.exception.UnprocessableEntityException;
import com.myapp.myapp.model.OrderStatus;
import org.springframework.stereotype.Component;

@Component
public class OrderStateMachine {

    public boolean canTransition(OrderStatus current, OrderStatus next) {
        if (current == null || next == null) {
            return false;
        }
        return switch (current) {
            case PENDING -> next == OrderStatus.CONFIRMED || next == OrderStatus.CANCELLED;
            case CONFIRMED -> next == OrderStatus.SHIPPED || next == OrderStatus.CANCELLED;
            case SHIPPED -> next == OrderStatus.DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }

    public void assertAdminTransitionAllowed(OrderStatus current, OrderStatus next) {
        boolean allowedAdminStep = switch (current) {
            case PENDING -> next == OrderStatus.CONFIRMED;
            case CONFIRMED -> next == OrderStatus.SHIPPED;
            case SHIPPED -> next == OrderStatus.DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
        if (!allowedAdminStep) {
            throw new UnprocessableEntityException(
                    "Không thể chuyển trạng thái đơn hàng từ " + current + " sang " + next);
        }
    }

    public void assertCancellable(OrderStatus current) {
        if (!canTransition(current, OrderStatus.CANCELLED)) {
            throw new ConflictException("Không thể hủy đơn hàng ở trạng thái " + current);
        }
    }
}


package com.myapp.myapp.mapper;

import java.util.List;

import com.myapp.myapp.dto.AddressResponse;
import com.myapp.myapp.dto.OrderItemResponse;
import com.myapp.myapp.dto.OrderResponse;
import com.myapp.myapp.model.Address;
import com.myapp.myapp.model.Order;
import com.myapp.myapp.model.OrderItem;
import com.myapp.myapp.model.User;
import org.springframework.stereotype.Component;

@Component
public class OrderMapper {

    public OrderResponse toResponse(Order order) {
        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(this::toItemResponse)
                .toList();

        User user = order.getUser();
        String customerName = null;
        String customerEmail = null;
        if (user != null) {
            String fullName = ((user.getFirstName() != null ? user.getFirstName() : "")
                    + " "
                    + (user.getLastName() != null ? user.getLastName() : "")).trim();
            customerName = fullName.isEmpty() ? user.getEmail() : fullName;
            customerEmail = user.getEmail();
        }

        AddressResponse addressResponse = toAddressResponse(order.getShippingAddress());

        return new OrderResponse(
                order.getId(),
                order.getStatus(),
                order.getPaymentMethod(),
                order.getItemsPrice(),
                order.getShippingPrice(),
                order.getTaxPrice(),
                order.getTotalPrice(),
                order.isPaid(),
                order.getPaidAt(),
                order.isDelivered(),
                order.getDeliveredAt(),
                order.getCreatedAt(),
                itemResponses,
                customerName,
                customerEmail,
                addressResponse);
    }

    private OrderItemResponse toItemResponse(OrderItem item) {
        OrderItemResponse response = new OrderItemResponse();
        response.setId(item.getId());
        response.setProductId(item.getProduct().getId());
        response.setProductName(item.getProductName());
        response.setProductSlug(item.getProduct().getSlug());
        response.setImageUrl(item.getImageUrl());
        response.setQuantity(item.getQuantity());
        response.setUnitPrice(item.getUnitPrice());
        response.setSubtotal(item.getSubtotal());
        return response;
    }

    private AddressResponse toAddressResponse(Address address) {
        if (address == null) {
            return null;
        }
        return new AddressResponse(
                address.getId(),
                address.getUser() != null ? address.getUser().getId() : null,
                address.getFullName(),
                address.getStreet(),
                address.getCity(),
                address.getPostalCode(),
                address.getCountry(),
                address.isDefaultAddress(),
                address.getCreatedAt());
    }
}

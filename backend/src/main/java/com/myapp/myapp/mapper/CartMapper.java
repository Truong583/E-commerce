package com.myapp.myapp.mapper;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Component;

import com.myapp.myapp.dto.CartItemResponse;
import com.myapp.myapp.dto.CartResponse;
import com.myapp.myapp.model.Cart;
import com.myapp.myapp.model.CartItem;

@Component
public class CartMapper {

    public CartResponse toResponse(Cart cart) {
        List<CartItemResponse> itemResponses = cart.getItems().stream()
                .map(this::toItemResponse)
                .toList();

        BigDecimal total = itemResponses.stream()
                .map(CartItemResponse::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        CartResponse response = new CartResponse();
        response.setCartId(cart.getId());
        response.setItems(itemResponses);
        response.setTotalPrice(total);
        return response;
    }

    public CartResponse emptyResponse() {
        CartResponse emptyCart = new CartResponse();
        emptyCart.setCartId(null);
        emptyCart.setItems(List.of());
        emptyCart.setTotalPrice(BigDecimal.ZERO);
        return emptyCart;
    }

    private CartItemResponse toItemResponse(CartItem item) {
        BigDecimal price = item.getProduct().getPrice();
        CartItemResponse response = new CartItemResponse();
        response.setId(item.getId());
        response.setProductId(item.getProduct().getId());
        response.setProductName(item.getProduct().getName());
        response.setQuantity(item.getQuantity());
        response.setPrice(price);
        response.setSubtotal(price.multiply(BigDecimal.valueOf(item.getQuantity())));
        return response;
    }
}


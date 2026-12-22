package com.myapp.myapp.mapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import com.myapp.myapp.dto.CartItemResponse;
import com.myapp.myapp.dto.CartResponse;
import com.myapp.myapp.model.Cart;
import com.myapp.myapp.model.CartItem;
import com.myapp.myapp.service.PricingCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CartMapper {

    private final PricingCalculator pricingCalculator;

    public CartResponse toResponse(Cart cart) {
        List<CartItemResponse> itemResponses = cart.getItems().stream()
                .map(this::toItemResponse)
                .toList();

        BigDecimal rawItemsPrice = itemResponses.stream()
                .map(CartItemResponse::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        PricingCalculator.PriceBreakdown breakdown = pricingCalculator.calculate(rawItemsPrice);

        CartResponse response = new CartResponse();
        response.setCartId(cart.getId());
        response.setItems(itemResponses);
        response.setItemsPrice(breakdown.itemsPrice());
        response.setShippingPrice(breakdown.shippingPrice());
        response.setTaxPrice(breakdown.taxPrice());
        response.setTotalPrice(breakdown.totalPrice());
        return response;
    }

    public CartResponse emptyResponse() {
        PricingCalculator.PriceBreakdown breakdown = pricingCalculator.calculate(BigDecimal.ZERO);
        CartResponse emptyCart = new CartResponse();
        emptyCart.setCartId(null);
        emptyCart.setItems(List.of());
        emptyCart.setItemsPrice(breakdown.itemsPrice());
        emptyCart.setShippingPrice(breakdown.shippingPrice());
        emptyCart.setTaxPrice(breakdown.taxPrice());
        emptyCart.setTotalPrice(breakdown.totalPrice());
        return emptyCart;
    }

    private CartItemResponse toItemResponse(CartItem item) {
        BigDecimal unitPrice = item.getProduct().getPrice().setScale(2, RoundingMode.HALF_UP);
        CartItemResponse response = new CartItemResponse();
        response.setItemId(item.getId());
        response.setProductId(item.getProduct().getId());
        response.setProductName(item.getProduct().getName());
        response.setProductSlug(item.getProduct().getSlug());
        response.setImageUrl(item.getProduct().getImageUrl());
        response.setQuantity(item.getQuantity());
        response.setUnitPrice(unitPrice);
        response.setSubtotal(unitPrice.multiply(BigDecimal.valueOf(item.getQuantity()))
                .setScale(2, RoundingMode.HALF_UP));
        return response;
    }
}

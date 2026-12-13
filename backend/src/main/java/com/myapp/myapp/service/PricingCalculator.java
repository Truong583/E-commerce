package com.myapp.myapp.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.stereotype.Component;

@Component
public class PricingCalculator {

    private static final BigDecimal FREE_SHIPPING_THRESHOLD = new BigDecimal("100.00");
    private static final BigDecimal FLAT_SHIPPING_FEE = new BigDecimal("10.00");
    private static final BigDecimal TAX_RATE = new BigDecimal("0.15");

    public PriceBreakdown calculate(BigDecimal rawItemsPrice) {
        BigDecimal itemsPrice = (rawItemsPrice != null ? rawItemsPrice : BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        if (itemsPrice.compareTo(BigDecimal.ZERO) <= 0) {
            BigDecimal zero = new BigDecimal("0.00");
            return new PriceBreakdown(zero, zero, zero, zero);
        }

        BigDecimal shippingPrice = itemsPrice.compareTo(FREE_SHIPPING_THRESHOLD) >= 0
                ? new BigDecimal("0.00")
                : FLAT_SHIPPING_FEE;
        BigDecimal taxPrice = itemsPrice.multiply(TAX_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalPrice = itemsPrice.add(shippingPrice).add(taxPrice).setScale(2, RoundingMode.HALF_UP);
        return new PriceBreakdown(itemsPrice, shippingPrice, taxPrice, totalPrice);
    }

    public record PriceBreakdown(
            BigDecimal itemsPrice,
            BigDecimal shippingPrice,
            BigDecimal taxPrice,
            BigDecimal totalPrice
    ) {
    }
}


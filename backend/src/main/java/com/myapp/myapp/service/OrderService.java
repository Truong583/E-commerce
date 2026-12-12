package com.myapp.myapp.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.myapp.myapp.dto.OrderResponse;
import com.myapp.myapp.exception.BadRequestException;
import com.myapp.myapp.exception.ForbiddenException;
import com.myapp.myapp.exception.ResourceNotFoundException;
import com.myapp.myapp.mapper.OrderMapper;
import com.myapp.myapp.model.Cart;
import com.myapp.myapp.model.CartItem;
import com.myapp.myapp.model.Order;
import com.myapp.myapp.model.OrderItem;
import com.myapp.myapp.model.OrderStatus;
import com.myapp.myapp.model.Product;
import com.myapp.myapp.model.User;
import com.myapp.myapp.repository.CartRepository;
import com.myapp.myapp.repository.OrderRepository;
import com.myapp.myapp.repository.ProductRepository;
import com.myapp.myapp.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final OrderMapper orderMapper;

    @Transactional
    public OrderResponse placeOrder(Long userId) {
        User user = findUserOrThrow(userId);
        Cart cart = cartRepository.findByUserId(userId)
                .filter(c -> !c.getItems().isEmpty())
                .orElseThrow(() -> new BadRequestException("Giỏ hàng đang trống, không thể đặt hàng"));

        Order order = new Order();
        order.setUser(user);
        order.setStatus(OrderStatus.PENDING);

        BigDecimal totalAmount = populateOrderItemsAndDeductStock(order, cart);
        order.setTotalAmount(totalAmount);

        Order savedOrder = orderRepository.save(order);
        clearCart(cart);

        return orderMapper.toResponse(savedOrder);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getUserOrders(Long userId) {
        findUserOrThrow(userId);
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(orderMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long userId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại"));

        if (!order.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Bạn không có quyền truy cập đơn hàng này");
        }

        return orderMapper.toResponse(order);
    }

    private User findUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User không tồn tại"));
    }

    private BigDecimal populateOrderItemsAndDeductStock(Order order, Cart cart) {
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (CartItem cartItem : cart.getItems()) {
            Product product = cartItem.getProduct();
            if (product.getStockQuantity() < cartItem.getQuantity()) {
                throw new BadRequestException(
                        "Sản phẩm '" + product.getName() + "' không đủ số lượng tồn kho");
            }

            product.setStockQuantity(product.getStockQuantity() - cartItem.getQuantity());
            productRepository.save(product);

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setProduct(product);
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setPrice(product.getPrice());
            order.getItems().add(orderItem);

            BigDecimal subtotal = product.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            totalAmount = totalAmount.add(subtotal);
        }

        return totalAmount;
    }

    private void clearCart(Cart cart) {
        cart.getItems().clear();
        cartRepository.save(cart);
    }
}

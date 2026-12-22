package com.myapp.myapp.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.myapp.myapp.dto.CreateOrderRequest;
import com.myapp.myapp.dto.OrderResponse;
import com.myapp.myapp.dto.PageResponse;
import com.myapp.myapp.exception.BadRequestException;
import com.myapp.myapp.exception.ConflictException;
import com.myapp.myapp.exception.ResourceNotFoundException;
import com.myapp.myapp.exception.UnauthorizedException;
import com.myapp.myapp.mapper.OrderMapper;
import com.myapp.myapp.model.Address;
import com.myapp.myapp.model.Cart;
import com.myapp.myapp.model.CartItem;
import com.myapp.myapp.model.Order;
import com.myapp.myapp.model.OrderItem;
import com.myapp.myapp.model.OrderStatus;
import com.myapp.myapp.model.Product;
import com.myapp.myapp.model.ProductType;
import com.myapp.myapp.model.User;
import com.myapp.myapp.repository.AddressRepository;
import com.myapp.myapp.repository.CartRepository;
import com.myapp.myapp.repository.OrderRepository;
import com.myapp.myapp.repository.ProductRepository;
import com.myapp.myapp.repository.UserRepository;
import com.myapp.myapp.security.AuthenticatedUser;
import com.myapp.myapp.security.OwnershipGuard;
import com.myapp.myapp.util.PaginationUtils;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderService {

    private static final Map<String, String> ALLOWED_PAYMENT_METHODS = Map.of(
            "stripe", "Stripe",
            "paypal", "PayPal",
            "cashondelivery", "CashOnDelivery");

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final OrderMapper orderMapper;
    private final OwnershipGuard ownershipGuard;
    private final PricingCalculator pricingCalculator;
    private final AuditLogService auditLogService;
    private final OrderStateMachine orderStateMachine;

    @Transactional
    public OrderResponse placeOrder(AuthenticatedUser actor, CreateOrderRequest request) {
        Long userId = requireActorId(actor);
        User user = findUserOrThrow(userId);

        Address shippingAddress = addressRepository.findById(request.shippingAddressId())
                .orElseThrow(() -> new ResourceNotFoundException("Địa chỉ giao hàng không tồn tại"));
        ownershipGuard.requireOwnerOrAdmin(
                actor,
                shippingAddress.getUser().getId(),
                "Bạn không có quyền sử dụng địa chỉ giao hàng này");

        String paymentMethod = normalizePaymentMethod(request.paymentMethod());

        Cart cart = cartRepository.findByUserId(userId)
                .filter(c -> !c.getItems().isEmpty())
                .orElseThrow(() -> new BadRequestException("Giỏ hàng đang trống, không thể đặt hàng"));

        Order order = new Order();
        order.setUser(user);
        order.setShippingAddress(shippingAddress);
        order.setPaymentMethod(paymentMethod);
        order.setStatus(OrderStatus.PENDING);

        BigDecimal rawItemsPrice = populateOrderItemsAndDeductStock(order, cart);
        PricingCalculator.PriceBreakdown breakdown = pricingCalculator.calculate(rawItemsPrice);
        order.setItemsPrice(breakdown.itemsPrice());
        order.setShippingPrice(breakdown.shippingPrice());
        order.setTaxPrice(breakdown.taxPrice());
        order.setTotalPrice(breakdown.totalPrice());

        Order savedOrder = orderRepository.save(order);
        clearCart(cart);

        auditLogService.record(
                user,
                "ORDER_CREATED",
                "ORDER",
                savedOrder.getId().toString(),
                Map.of("status", savedOrder.getStatus().name(), "totalPrice", savedOrder.getTotalPrice()));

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
    public OrderResponse getOrderById(AuthenticatedUser actor, Long orderId) {
        Order order = findOrderOrThrow(orderId);
        ownershipGuard.requireOwnerOrAdmin(
                actor,
                order.getUser().getId(),
                "Bạn không có quyền truy cập đơn hàng này");
        return orderMapper.toResponse(order);
    }

    @Transactional
    public OrderResponse payOrder(AuthenticatedUser actor, Long orderId) {
        Order order = findOrderForUpdateOrThrow(orderId);
        ownershipGuard.requireOwnerOrAdmin(
                actor,
                order.getUser().getId(),
                "Bạn không có quyền thanh toán đơn hàng này");

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new ConflictException("Không thể thanh toán đơn hàng đã bị hủy");
        }
        if (order.isPaid()) {
            throw new ConflictException("Đơn hàng đã được thanh toán trước đó");
        }

        order.setPaid(true);
        order.setPaidAt(Instant.now());
        Order saved = orderRepository.save(order);

        auditLogService.record(
                actor.getId(),
                "ORDER_PAID",
                "ORDER",
                saved.getId().toString(),
                Map.of("totalPrice", saved.getTotalPrice()));

        return orderMapper.toResponse(saved);
    }

    @Transactional
    public OrderResponse cancelOrder(AuthenticatedUser actor, Long orderId) {
        Order order = findOrderForUpdateOrThrow(orderId);
        ownershipGuard.requireOwnerOrAdmin(
                actor,
                order.getUser().getId(),
                "Bạn không có quyền hủy đơn hàng này");

        orderStateMachine.assertCancellable(order.getStatus());

        List<OrderItem> sortedItems = order.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getProduct().getId()))
                .toList();
        for (OrderItem item : sortedItems) {
            productRepository.restoreStock(item.getProduct().getId(), item.getQuantity());
        }

        order.setStatus(OrderStatus.CANCELLED);
        Order saved = orderRepository.save(order);

        auditLogService.record(
                actor.getId(),
                "ORDER_CANCELLED",
                "ORDER",
                saved.getId().toString(),
                Map.of("restoredItems", saved.getItems().size()));

        return orderMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getAllOrders(
            OrderStatus status,
            Long userId,
            Boolean paid,
            Instant from,
            Instant to,
            int page,
            int size) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("Khoảng thời gian không hợp lệ: from phải nhỏ hơn hoặc bằng to");
        }

        Pageable pageable = PaginationUtils.createPageable(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        Specification<Order> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (userId != null) {
                predicates.add(cb.equal(root.get("user").get("id"), userId));
            }
            if (paid != null) {
                predicates.add(cb.equal(root.get("paid"), paid));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<Order> result = orderRepository.findAll(spec, pageable);
        return PageResponse.from(result.map(orderMapper::toResponse));
    }

    @Transactional
    public OrderResponse updateOrderStatus(AuthenticatedUser admin, Long orderId, OrderStatus nextStatus) {
        Order order = findOrderForUpdateOrThrow(orderId);
        OrderStatus currentStatus = order.getStatus();

        orderStateMachine.assertAdminTransitionAllowed(currentStatus, nextStatus);

        order.setStatus(nextStatus);
        if (nextStatus == OrderStatus.DELIVERED) {
            order.setDelivered(true);
            order.setDeliveredAt(Instant.now());
        }

        Order saved = orderRepository.save(order);
        auditLogService.record(
                admin != null ? admin.getId() : null,
                "ORDER_STATUS_UPDATED",
                "ORDER",
                saved.getId().toString(),
                Map.of("from", currentStatus.name(), "to", nextStatus.name()));

        return orderMapper.toResponse(saved);
    }

    private BigDecimal populateOrderItemsAndDeductStock(Order order, Cart cart) {
        BigDecimal itemsPrice = BigDecimal.ZERO;
        List<CartItem> sortedItems = cart.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getProduct().getId()))
                .toList();

        for (CartItem cartItem : sortedItems) {
            Product product = productRepository.findById(cartItem.getProduct().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không tồn tại"));

            if (!product.isActive() || product.getProductType() != ProductType.DIRECT) {
                throw new BadRequestException(
                        "Sản phẩm '" + product.getName() + "' không khả dụng để đặt hàng trực tiếp");
            }

            int updatedRows = productRepository.deductStockIfAvailable(product.getId(), cartItem.getQuantity());
            if (updatedRows == 0) {
                throw new ConflictException(
                        "Sản phẩm '" + product.getName() + "' không đủ số lượng tồn kho");
            }

            BigDecimal unitPrice = product.getPrice().setScale(2, RoundingMode.HALF_UP);
            BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(cartItem.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setProduct(product);
            orderItem.setProductName(product.getName());
            orderItem.setImageUrl(product.getImageUrl());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setUnitPrice(unitPrice);
            orderItem.setSubtotal(subtotal);
            order.getItems().add(orderItem);

            itemsPrice = itemsPrice.add(subtotal);
        }

        return itemsPrice;
    }

    private void clearCart(Cart cart) {
        cart.getItems().clear();
        cartRepository.save(cart);
    }

    private String normalizePaymentMethod(String rawPaymentMethod) {
        String key = rawPaymentMethod.trim().toLowerCase(Locale.ROOT);
        String canonical = ALLOWED_PAYMENT_METHODS.get(key);
        if (canonical == null) {
            throw new BadRequestException("Phương thức thanh toán phải là Stripe, PayPal hoặc CashOnDelivery");
        }
        return canonical;
    }

    private Long requireActorId(AuthenticatedUser actor) {
        if (actor == null) {
            throw new UnauthorizedException("Vui lòng đăng nhập để tiếp tục");
        }
        return actor.getId();
    }

    private User findUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User không tồn tại"));
    }

    private Order findOrderOrThrow(Long orderId) {
        return orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại"));
    }

    private Order findOrderForUpdateOrThrow(Long orderId) {
        return orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại"));
    }
}

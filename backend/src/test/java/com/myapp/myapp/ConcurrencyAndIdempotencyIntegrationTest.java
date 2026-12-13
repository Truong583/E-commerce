package com.myapp.myapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import com.myapp.myapp.model.Address;
import com.myapp.myapp.model.Cart;
import com.myapp.myapp.model.CartItem;
import com.myapp.myapp.model.Category;
import com.myapp.myapp.model.Order;
import com.myapp.myapp.model.OrderStatus;
import com.myapp.myapp.model.Product;
import com.myapp.myapp.model.ProductType;
import com.myapp.myapp.model.Role;
import com.myapp.myapp.model.User;
import com.myapp.myapp.model.UserRole;
import com.myapp.myapp.repository.AddressRepository;
import com.myapp.myapp.repository.AuditLogRepository;
import com.myapp.myapp.repository.CartItemRepository;
import com.myapp.myapp.repository.CartRepository;
import com.myapp.myapp.repository.CategoryRepository;
import com.myapp.myapp.repository.OrderRepository;
import com.myapp.myapp.repository.PaymentEventRepository;
import com.myapp.myapp.repository.ProductRepository;
import com.myapp.myapp.repository.RoleRepository;
import com.myapp.myapp.repository.UserRepository;
import com.myapp.myapp.repository.UserSessionRepository;
import com.myapp.myapp.security.AuthenticatedUser;
import com.myapp.myapp.security.JwtService;
import com.myapp.myapp.security.WebhookSignatureVerifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
class ConcurrencyAndIdempotencyIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserSessionRepository userSessionRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PaymentEventRepository paymentEventRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private WebhookSignatureVerifier webhookSignatureVerifier;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private MockMvc mockMvc;
    private final List<String> createdEmails = new ArrayList<>();
    private final List<Long> createdProductIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @AfterEach
    void tearDown() {
        transactionTemplate.executeWithoutResult(status -> {
            List<Long> orderIdsToDelete = new ArrayList<>();
            List<User> usersToDelete = new ArrayList<>();
            for (String email : createdEmails) {
                userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
                    usersToDelete.add(user);
                    orderRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                            .forEach(order -> orderIdsToDelete.add(order.getId()));
                });
            }

            if (!orderIdsToDelete.isEmpty()) {
                paymentEventRepository.deleteByOrderIdIn(orderIdsToDelete);
                paymentEventRepository.flush();
            }

            for (User user : usersToDelete) {
                auditLogRepository.deleteByActorUserId(user.getId());
                List<Order> orders = orderRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
                if (!orders.isEmpty()) {
                    orderRepository.deleteAll(orders);
                }
                cartRepository.findByUserId(user.getId()).ifPresent(cart -> {
                    cart.getItems().clear();
                    cartRepository.saveAndFlush(cart);
                    cartRepository.delete(cart);
                    user.setCart(null);
                });
                userSessionRepository.deleteByUserId(user.getId());
                addressRepository.deleteByUserId(user.getId());
                user.getAddresses().clear();
                userRepository.delete(user);
            }

            for (Long productId : createdProductIds) {
                productRepository.findById(productId).ifPresent(productRepository::delete);
            }
        });
        createdEmails.clear();
        createdProductIds.clear();
    }

    @Test
    void concurrentCheckout_50ThreadsCompetingFor1Stock_exactly1SucceedsAndStockNeverNegative() throws Exception {
        runConcurrentCheckoutScenario(1, 50);
    }

    @Test
    void concurrentCheckout_50ThreadsCompetingFor5Stock_exactly5SucceedAndStockZero() throws Exception {
        runConcurrentCheckoutScenario(5, 50);
    }

    @Test
    void concurrentCancel_20ThreadsCancellingSameOrder_restoresStockExactlyOnce() throws Exception {
        Product product = createDirectProduct(10);
        BuyerSetup buyer = createBuyersWithCart(product, 1, 3).get(0);

        MvcResult orderResult = mockMvc.perform(post("/api/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "shippingAddressId", buyer.addressId(),
                                "paymentMethod", "Stripe"))))
                .andExpect(status().isCreated())
                .andReturn();
        long orderId = objectMapper.readTree(orderResult.getResponse().getContentAsString()).get("id").asLong();
        assertThat(productRepository.findById(product.getId()).orElseThrow().getStockQuantity()).isEqualTo(7);

        int threads = 20;
        AtomicInteger okCount = new AtomicInteger();
        AtomicInteger conflictCount = new AtomicInteger();
        AtomicInteger unexpectedCount = new AtomicInteger();
        ConcurrentLinkedQueue<String> errors = new ConcurrentLinkedQueue<>();

        runInParallel(threads, index -> {
            try {
                MvcResult res = mockMvc.perform(post("/api/orders/{id}/cancel", orderId)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyer.accessToken()))
                        .andReturn();
                int sc = res.getResponse().getStatus();
                if (sc == 200) {
                    okCount.incrementAndGet();
                } else if (sc == 409) {
                    conflictCount.incrementAndGet();
                } else {
                    unexpectedCount.incrementAndGet();
                    errors.add("cancel status=" + sc + " body=" + res.getResponse().getContentAsString());
                }
            } catch (Exception ex) {
                unexpectedCount.incrementAndGet();
                errors.add(ex.getClass().getSimpleName() + ": " + ex.getMessage());
            }
        });

        assertThat(errors).isEmpty();
        assertThat(unexpectedCount.get()).isZero();
        assertThat(okCount.get()).isEqualTo(1);
        assertThat(conflictCount.get()).isEqualTo(threads - 1);
        assertThat(orderRepository.findById(orderId).orElseThrow().getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(productRepository.findById(product.getId()).orElseThrow().getStockQuantity()).isEqualTo(10);
    }

    @Test
    void paymentWebhook_rejectsInvalidSignature_andHandles20ConcurrentDuplicateEventsIdempotently() throws Exception {
        Product product = createDirectProduct(5);
        BuyerSetup buyer = createBuyersWithCart(product, 1, 2).get(0);

        MvcResult orderResult = mockMvc.perform(post("/api/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "shippingAddressId", buyer.addressId(),
                                "paymentMethod", "Stripe"))))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode orderJson = objectMapper.readTree(orderResult.getResponse().getContentAsString());
        long orderId = orderJson.get("id").asLong();
        BigDecimal totalPrice = new BigDecimal(orderJson.get("totalPrice").asText());

        String eventId = "evt_test_" + UUID.randomUUID().toString().replace("-", "");
        String rawBody = objectMapper.writeValueAsString(Map.of(
                "eventId", eventId,
                "orderId", orderId,
                "provider", "Stripe",
                "amount", totalPrice,
                "paymentStatus", "SUCCEEDED"));

        // Invalid signature -> 401 Unauthorized
        mockMvc.perform(post("/api/payments/webhook")
                        .header("X-Webhook-Signature", "invalid-signature-hex")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rawBody))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        String validSignature = "sha256=" + webhookSignatureVerifier.sign(rawBody);
        int threads = 20;
        AtomicInteger processedCount = new AtomicInteger();
        AtomicInteger duplicateCount = new AtomicInteger();
        AtomicInteger unexpectedCount = new AtomicInteger();
        ConcurrentLinkedQueue<String> errors = new ConcurrentLinkedQueue<>();

        runInParallel(threads, index -> {
            try {
                MvcResult res = mockMvc.perform(post("/api/payments/webhook")
                                .header("X-Webhook-Signature", validSignature)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(rawBody))
                        .andReturn();
                int sc = res.getResponse().getStatus();
                if (sc != 200) {
                    unexpectedCount.incrementAndGet();
                    errors.add("webhook status=" + sc + " body=" + res.getResponse().getContentAsString());
                    return;
                }
                JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
                if (json.get("duplicate").asBoolean()) {
                    duplicateCount.incrementAndGet();
                } else {
                    processedCount.incrementAndGet();
                }
            } catch (Exception ex) {
                unexpectedCount.incrementAndGet();
                errors.add(ex.getClass().getSimpleName() + ": " + ex.getMessage());
            }
        });

        assertThat(errors).isEmpty();
        assertThat(unexpectedCount.get()).isZero();
        assertThat(processedCount.get()).isEqualTo(1);
        assertThat(duplicateCount.get()).isEqualTo(threads - 1);

        Order paidOrder = orderRepository.findById(orderId).orElseThrow();
        assertThat(paidOrder.isPaid()).isTrue();
        assertThat(paidOrder.getPaidAt()).isNotNull();
        assertThat(paymentEventRepository.countByEventId(eventId)).isEqualTo(1);
    }

    @Test
    void orderStateMachine_blocksAllInvalidTransitionsWith422() throws Exception {
        String adminToken = createAdminToken();
        Product product = createDirectProduct(5);
        BuyerSetup buyer = createBuyersWithCart(product, 1, 1).get(0);

        MvcResult orderResult = mockMvc.perform(post("/api/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "shippingAddressId", buyer.addressId(),
                                "paymentMethod", "CashOnDelivery"))))
                .andExpect(status().isCreated())
                .andReturn();
        long orderId = objectMapper.readTree(orderResult.getResponse().getContentAsString()).get("id").asLong();

        // PENDING -> SHIPPED / DELIVERED / CANCELLED via admin status endpoint -> 422
        for (OrderStatus invalidNext : List.of(OrderStatus.SHIPPED, OrderStatus.DELIVERED, OrderStatus.CANCELLED)) {
            mockMvc.perform(patch("/api/admin/orders/{id}/status", orderId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("status", invalidNext.name()))))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.status").value(422));
        }

        // PENDING -> CONFIRMED -> 200
        mockMvc.perform(patch("/api/admin/orders/{id}/status", orderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CONFIRMED"))))
                .andExpect(status().isOk());

        // CONFIRMED -> DELIVERED -> 422
        mockMvc.perform(patch("/api/admin/orders/{id}/status", orderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "DELIVERED"))))
                .andExpect(status().isUnprocessableEntity());

        // CONFIRMED -> SHIPPED -> DELIVERED -> 200
        mockMvc.perform(patch("/api/admin/orders/{id}/status", orderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "SHIPPED"))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/admin/orders/{id}/status", orderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "DELIVERED"))))
                .andExpect(status().isOk());

        // DELIVERED -> CONFIRMED -> 422
        mockMvc.perform(patch("/api/admin/orders/{id}/status", orderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CONFIRMED"))))
                .andExpect(status().isUnprocessableEntity());
    }

    private void runConcurrentCheckoutScenario(int initialStock, int threads) throws Exception {
        Product product = createDirectProduct(initialStock);
        List<BuyerSetup> buyers = createBuyersWithCart(product, threads, 1);

        AtomicInteger createdCount = new AtomicInteger();
        AtomicInteger conflictCount = new AtomicInteger();
        AtomicInteger unexpectedCount = new AtomicInteger();
        ConcurrentLinkedQueue<String> errors = new ConcurrentLinkedQueue<>();

        runInParallel(threads, index -> {
            BuyerSetup buyer = buyers.get(index);
            try {
                MvcResult res = mockMvc.perform(post("/api/orders")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyer.accessToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                        "shippingAddressId", buyer.addressId(),
                                        "paymentMethod", "Stripe"))))
                        .andReturn();
                int sc = res.getResponse().getStatus();
                if (sc == 201) {
                    createdCount.incrementAndGet();
                } else if (sc == 409) {
                    conflictCount.incrementAndGet();
                } else {
                    unexpectedCount.incrementAndGet();
                    errors.add("checkout status=" + sc + " body=" + res.getResponse().getContentAsString());
                }
            } catch (Exception ex) {
                unexpectedCount.incrementAndGet();
                errors.add(ex.getClass().getSimpleName() + ": " + ex.getMessage());
            }
        });

        assertThat(errors).isEmpty();
        assertThat(unexpectedCount.get()).isZero();
        assertThat(createdCount.get()).isEqualTo(initialStock);
        assertThat(conflictCount.get()).isEqualTo(threads - initialStock);

        Product reloaded = productRepository.findById(product.getId()).orElseThrow();
        assertThat(reloaded.getStockQuantity()).isZero();

        long createdOrders = transactionTemplate.execute(status -> buyers.stream()
                .mapToLong(b -> orderRepository.findByUserIdOrderByCreatedAtDesc(b.userId()).size())
                .sum());
        assertThat(createdOrders).isEqualTo(initialStock);
    }

    private Product createDirectProduct(int stock) {
        return transactionTemplate.execute(status -> {
            Category category = categoryRepository.findBySlugIgnoreCase("tech-setup").orElseThrow();
            String suffix = UUID.randomUUID().toString().substring(0, 8);
            Product product = new Product();
            product.setCategory(category);
            product.setProductType(ProductType.DIRECT);
            product.setName("Flash Drop Item " + suffix);
            product.setSlug("flash-drop-" + suffix);
            product.setBrand("Prostore");
            product.setDescription("Limited concurrency test product");
            product.setPrice(new BigDecimal("120.00"));
            product.setStockQuantity(stock);
            product.setImageUrl("/images/sample-products/p5-1.jpg");
            product.setImages(List.of("/images/sample-products/p5-1.jpg"));
            product.setActive(true);
            Product saved = productRepository.save(product);
            createdProductIds.add(saved.getId());
            return saved;
        });
    }

    private List<BuyerSetup> createBuyersWithCart(Product product, int count, int quantityInCart) {
        return transactionTemplate.execute(status -> {
            Role customerRole = roleRepository.findByCode(UserRole.CUSTOMER).orElseThrow();
            String encodedPw = passwordEncoder.encode("Password123!");
            List<BuyerSetup> buyers = new ArrayList<>(count);

            for (int i = 0; i < count; i++) {
                String email = "conc-" + i + "-" + UUID.randomUUID().toString().substring(0, 8) + "@prostore.test";
                createdEmails.add(email);

                User user = new User();
                user.setRole(customerRole);
                user.setEmail(email);
                user.setPasswordHash(encodedPw);
                user.setFirstName("Buyer" + i);
                user.setLastName("Concurrent");
                user.setActive(true);
                User savedUser = userRepository.save(user);

                Address address = new Address();
                address.setUser(savedUser);
                address.setFullName("Buyer " + i);
                address.setStreet("100 Concurrency St");
                address.setCity("Ho Chi Minh City");
                address.setPostalCode("700000");
                address.setCountry("Vietnam");
                address.setDefaultAddress(true);
                Address savedAddress = addressRepository.save(address);

                Cart cart = new Cart();
                cart.setUser(savedUser);
                Cart savedCart = cartRepository.save(cart);

                CartItem item = new CartItem();
                item.setCart(savedCart);
                item.setProduct(product);
                item.setQuantity(quantityInCart);
                cartItemRepository.save(item);

                String token = jwtService.generateAccessToken(AuthenticatedUser.from(savedUser));
                buyers.add(new BuyerSetup(savedUser.getId(), savedAddress.getId(), token));
            }
            return buyers;
        });
    }

    private String createAdminToken() {
        return transactionTemplate.execute(status -> {
            Role adminRole = roleRepository.findByCode(UserRole.ADMIN).orElseThrow();
            String email = "conc-admin-" + UUID.randomUUID().toString().substring(0, 8) + "@prostore.test";
            createdEmails.add(email);

            User admin = new User();
            admin.setRole(adminRole);
            admin.setEmail(email);
            admin.setPasswordHash(passwordEncoder.encode("AdminPassword123!"));
            admin.setFirstName("Admin");
            admin.setLastName("StateMachine");
            admin.setActive(true);
            User savedAdmin = userRepository.save(admin);
            return jwtService.generateAccessToken(AuthenticatedUser.from(savedAdmin));
        });
    }

    private void runInParallel(int threads, IntConsumerChecked task) throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch readyLatch = new CountDownLatch(threads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threads);

        for (int i = 0; i < threads; i++) {
            final int idx = i;
            executor.submit(() -> {
                readyLatch.countDown();
                try {
                    startLatch.await();
                    task.accept(idx);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        assertThat(readyLatch.await(15, TimeUnit.SECONDS)).isTrue();
        startLatch.countDown();
        assertThat(doneLatch.await(60, TimeUnit.SECONDS)).isTrue();
        executor.shutdown();
    }

    @FunctionalInterface
    private interface IntConsumerChecked {
        void accept(int index);
    }

    private record BuyerSetup(Long userId, Long addressId, String accessToken) {
    }
}


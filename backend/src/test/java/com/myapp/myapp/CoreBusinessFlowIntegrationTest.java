package com.myapp.myapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.myapp.myapp.model.Category;
import com.myapp.myapp.model.Order;
import com.myapp.myapp.model.OrderStatus;
import com.myapp.myapp.model.Product;
import com.myapp.myapp.model.Role;
import com.myapp.myapp.model.User;
import com.myapp.myapp.model.UserRole;
import com.myapp.myapp.repository.AddressRepository;
import com.myapp.myapp.repository.AuditLogRepository;
import com.myapp.myapp.repository.CartRepository;
import com.myapp.myapp.repository.CategoryRepository;
import com.myapp.myapp.repository.OrderRepository;
import com.myapp.myapp.repository.ProductRepository;
import com.myapp.myapp.repository.RoleRepository;
import com.myapp.myapp.repository.UserRepository;
import com.myapp.myapp.repository.UserSessionRepository;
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
class CoreBusinessFlowIntegrationTest {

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
    private OrderRepository orderRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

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
            for (String email : createdEmails) {
                userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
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
                });
            }
            for (Long productId : createdProductIds) {
                productRepository.findById(productId).ifPresent(productRepository::delete);
            }
        });
        createdEmails.clear();
        createdProductIds.clear();
    }

    @Test
    void flow1_catalogCartDirectVsAffiliate_checkoutPayAndCancelRestocks() throws Exception {
        String adminToken = createAndLoginAdmin("flow1-admin");
        String customerToken = registerCustomer("flow1-cust-a");
        String otherCustomerToken = registerCustomer("flow1-cust-b");
        Category category = categoryRepository.findBySlugIgnoreCase("menswear-style").orElseThrow();

        // Admin creates DIRECT product (stock = 5, price = 59.99) and AFFILIATE product
        String directSlug = "polo-test-" + uniqueSuffix();
        long directId = createProductAsAdmin(adminToken, Map.ofEntries(
                Map.entry("categoryId", category.getId()),
                Map.entry("productType", "DIRECT"),
                Map.entry("name", "Polo Stretch Test"),
                Map.entry("slug", directSlug),
                Map.entry("brand", "Polo"),
                Map.entry("description", "Stretch cotton test shirt"),
                Map.entry("price", 59.99),
                Map.entry("stockQuantity", 5),
                Map.entry("imageUrl", "/images/sample-products/p1-1.jpg"),
                Map.entry("isFeatured", true)));

        String affiliateSlug = "brooks-aff-" + uniqueSuffix();
        long affiliateId = createProductAsAdmin(adminToken, Map.ofEntries(
                Map.entry("categoryId", category.getId()),
                Map.entry("productType", "AFFILIATE"),
                Map.entry("name", "Brooks Affiliate Test"),
                Map.entry("slug", affiliateSlug),
                Map.entry("brand", "Brooks Brothers"),
                Map.entry("description", "Curated affiliate shirt"),
                Map.entry("price", 85.90),
                Map.entry("stockQuantity", 0),
                Map.entry("imageUrl", "/images/sample-products/p2-1.jpg"),
                Map.entry("merchant", "Shopee"),
                Map.entry("affiliateUrl", "https://shopee.vn"),
                Map.entry("isFeatured", true)));

        // Public catalog endpoints
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].slug", notNullValue()));

        mockMvc.perform(get("/api/products")
                        .param("keyword", directSlug)
                        .param("productType", "DIRECT")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].slug").value(directSlug))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/products/{slug}", affiliateSlug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productType").value("AFFILIATE"))
                .andExpect(jsonPath("$.merchant").value("Shopee"))
                .andExpect(jsonPath("$.affiliateUrl").value("https://shopee.vn"));

        // Attempting to add AFFILIATE product to cart -> 400 Bad Request
        mockMvc.perform(post("/api/carts/me/items")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", affiliateId,
                                "quantity", 1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Add DIRECT product qty 2 -> server calculates 119.98 + 0.00 shipping + 18.00 tax = 137.98
        MvcResult cartResult = mockMvc.perform(post("/api/carts/me/items")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", directId,
                                "quantity", 2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].productId").value(directId))
                .andExpect(jsonPath("$.itemsPrice").value(119.98))
                .andExpect(jsonPath("$.shippingPrice").value(0.00))
                .andExpect(jsonPath("$.taxPrice").value(18.00))
                .andExpect(jsonPath("$.totalPrice").value(137.98))
                .andReturn();

        long cartItemId = objectMapper.readTree(cartResult.getResponse().getContentAsString())
                .get("items").get(0).get("itemId").asLong();

        // Customer B trying to modify Customer A's cart item -> 403 IDOR
        mockMvc.perform(patch("/api/carts/me/items/{itemId}", cartItemId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherCustomerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("quantity", 1))))
                .andExpect(status().isForbidden());

        // Customer A creates shipping address and places order -> 201 Created
        long addressId = createAddress(customerToken);
        MvcResult orderResult = mockMvc.perform(post("/api/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "shippingAddressId", addressId,
                                "paymentMethod", "Stripe"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalPrice").value(137.98))
                .andExpect(jsonPath("$.isPaid").value(false))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andReturn();

        long orderId = objectMapper.readTree(orderResult.getResponse().getContentAsString()).get("id").asLong();

        // Verify DB: stock deducted 5 -> 3 and cart is cleared
        assertThat(productRepository.findById(directId).orElseThrow().getStockQuantity()).isEqualTo(3);
        mockMvc.perform(get("/api/carts/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty());

        // IDOR check on Order
        mockMvc.perform(get("/api/orders/{id}", orderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherCustomerToken))
                .andExpect(status().isForbidden());

        // Pay order -> 200 OK
        mockMvc.perform(put("/api/orders/{id}/pay", orderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isPaid").value(true))
                .andExpect(jsonPath("$.paidAt", notNullValue()));

        // Cancel order -> 200 OK and stock restored 3 -> 5
        mockMvc.perform(post("/api/orders/{id}/cancel", orderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertThat(productRepository.findById(directId).orElseThrow().getStockQuantity()).isEqualTo(5);
    }

    @Test
    void placeOrder_rollsBackAllChangesWhenSecondItemRunsOutOfStock() throws Exception {
        String adminToken = createAndLoginAdmin("rb-admin");
        String customerEmail = uniqueEmail("rb-cust");
        String customerToken = registerCustomerWithEmail(customerEmail);
        Category category = categoryRepository.findBySlugIgnoreCase("tech-setup").orElseThrow();

        long product1Id = createProductAsAdmin(adminToken, Map.ofEntries(
                Map.entry("categoryId", category.getId()),
                Map.entry("productType", "DIRECT"),
                Map.entry("name", "Keyboard Atomic 1"),
                Map.entry("slug", "kb-atomic-1-" + uniqueSuffix()),
                Map.entry("brand", "Keychron"),
                Map.entry("description", "Mechanical keyboard"),
                Map.entry("price", 120.00),
                Map.entry("stockQuantity", 10),
                Map.entry("imageUrl", "/images/sample-products/p5-1.jpg")));

        long product2Id = createProductAsAdmin(adminToken, Map.ofEntries(
                Map.entry("categoryId", category.getId()),
                Map.entry("productType", "DIRECT"),
                Map.entry("name", "Mouse Atomic 2"),
                Map.entry("slug", "mouse-atomic-2-" + uniqueSuffix()),
                Map.entry("brand", "Logitech"),
                Map.entry("description", "Wireless mouse"),
                Map.entry("price", 50.00),
                Map.entry("stockQuantity", 2),
                Map.entry("imageUrl", "/images/sample-products/p5-2.jpg")));

        // Add both products to cart (qty 3 of P1, qty 2 of P2)
        mockMvc.perform(post("/api/carts/me/items")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", product1Id,
                                "quantity", 3))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/carts/me/items")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", product2Id,
                                "quantity", 2))))
                .andExpect(status().isOk());

        long addressId = createAddress(customerToken);

        // Simulate concurrent buyer reducing Product 2 stock from 2 -> 1
        transactionTemplate.executeWithoutResult(status -> {
            Product p2 = productRepository.findById(product2Id).orElseThrow();
            p2.setStockQuantity(1);
            productRepository.save(p2);
        });

        // Checkout must fail with 409 Conflict and roll back Product 1 stock deduction + Order creation
        mockMvc.perform(post("/api/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "shippingAddressId", addressId,
                                "paymentMethod", "PayPal"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Verify zero dirty/partial state in DB
        assertThat(productRepository.findById(product1Id).orElseThrow().getStockQuantity()).isEqualTo(10);
        assertThat(productRepository.findById(product2Id).orElseThrow().getStockQuantity()).isEqualTo(1);

        User customer = userRepository.findByEmailIgnoreCase(customerEmail).orElseThrow();
        assertThat(orderRepository.findByUserIdOrderByCreatedAtDesc(customer.getId())).isEmpty();

        mockMvc.perform(get("/api/carts/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2));
    }

    @Test
    void flow2_adminCrudValidation_orderStateMachineAndAuditLogs() throws Exception {
        String adminToken = createAndLoginAdmin("flow2-admin");
        String customerToken = registerCustomer("flow2-cust");
        Category category = categoryRepository.findBySlugIgnoreCase("audio-gear").orElseThrow();

        // Server-side validation: negative price -> 400
        mockMvc.perform(post("/api/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("categoryId", category.getId()),
                                Map.entry("productType", "DIRECT"),
                                Map.entry("name", "Invalid Price Item"),
                                Map.entry("slug", "invalid-price-" + uniqueSuffix()),
                                Map.entry("brand", "Test"),
                                Map.entry("description", "Desc"),
                                Map.entry("price", -10.00),
                                Map.entry("stockQuantity", 5),
                                Map.entry("imageUrl", "/images/sample-products/p6-1.jpg")))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.price", notNullValue()));

        // Server-side validation: AFFILIATE without affiliateUrl -> 400
        mockMvc.perform(post("/api/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("categoryId", category.getId()),
                                Map.entry("productType", "AFFILIATE"),
                                Map.entry("name", "Missing URL Item"),
                                Map.entry("slug", "missing-url-" + uniqueSuffix()),
                                Map.entry("brand", "Test"),
                                Map.entry("description", "Desc"),
                                Map.entry("price", 49.00),
                                Map.entry("stockQuantity", 0),
                                Map.entry("imageUrl", "/images/sample-products/p6-1.jpg"),
                                Map.entry("merchant", "Amazon")))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Customer blocked from Admin product creation -> 403
        mockMvc.perform(post("/api/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("categoryId", category.getId()),
                                Map.entry("productType", "DIRECT"),
                                Map.entry("name", "Blocked"),
                                Map.entry("slug", "blocked-" + uniqueSuffix()),
                                Map.entry("brand", "Test"),
                                Map.entry("description", "Desc"),
                                Map.entry("price", 20.00),
                                Map.entry("stockQuantity", 1),
                                Map.entry("imageUrl", "/images/sample-products/p6-1.jpg")))))
                .andExpect(status().isForbidden());

        // Create, Update, Order, and verify Lifecycle + Soft Delete
        String slug = "stand-test-" + uniqueSuffix();
        long productId = createProductAsAdmin(adminToken, Map.ofEntries(
                Map.entry("categoryId", category.getId()),
                Map.entry("productType", "DIRECT"),
                Map.entry("name", "Monitor Stand"),
                Map.entry("slug", slug),
                Map.entry("brand", "Soundcraft"),
                Map.entry("description", "Aluminum isolation stand"),
                Map.entry("price", 64.50),
                Map.entry("stockQuantity", 4),
                Map.entry("imageUrl", "/images/sample-products/p6-2.jpg")));

        // Duplicate slug -> 409
        mockMvc.perform(post("/api/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("categoryId", category.getId()),
                                Map.entry("productType", "DIRECT"),
                                Map.entry("name", "Dup"),
                                Map.entry("slug", slug),
                                Map.entry("brand", "Soundcraft"),
                                Map.entry("description", "Dup"),
                                Map.entry("price", 64.50),
                                Map.entry("stockQuantity", 4),
                                Map.entry("imageUrl", "/images/sample-products/p6-2.jpg")))))
                .andExpect(status().isConflict());

        // Customer adds & places order
        mockMvc.perform(post("/api/carts/me/items")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", productId,
                                "quantity", 1))))
                .andExpect(status().isOk());

        long addressId = createAddress(customerToken);
        MvcResult orderResult = mockMvc.perform(post("/api/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "shippingAddressId", addressId,
                                "paymentMethod", "CashOnDelivery"))))
                .andExpect(status().isCreated())
                .andReturn();
        long orderId = objectMapper.readTree(orderResult.getResponse().getContentAsString()).get("id").asLong();

        // Invalid state jump PENDING -> DELIVERED -> 422 Unprocessable Entity
        mockMvc.perform(patch("/api/admin/orders/{id}/status", orderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "DELIVERED"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));

        // Valid state transitions: PENDING -> CONFIRMED -> SHIPPED -> DELIVERED
        for (OrderStatus nextStatus : List.of(OrderStatus.CONFIRMED, OrderStatus.SHIPPED, OrderStatus.DELIVERED)) {
            mockMvc.perform(patch("/api/admin/orders/{id}/status", orderId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("status", nextStatus.name()))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value(nextStatus.name()));
        }

        // Cannot cancel DELIVERED order -> 409 Conflict
        mockMvc.perform(post("/api/orders/{id}/cancel", orderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isConflict());

        // Soft-delete product that has order_items -> 200 OK & active=false
        mockMvc.perform(delete("/api/admin/products/{id}", productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());
        assertThat(productRepository.findById(productId).orElseThrow().isActive()).isFalse();

        // Admin views audit logs -> 200 OK
        mockMvc.perform(get("/api/admin/audit-logs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].action", hasItem("ORDER_STATUS_UPDATED")));
    }

    private long createProductAsAdmin(String adminToken, Map<String, Object> body) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();
        long id = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
        createdProductIds.add(id);
        return id;
    }

    private long createAddress(String customerToken) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/users/me/addresses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Minh Customer",
                                "street", "123 Nguyen Hue",
                                "city", "Ho Chi Minh City",
                                "postalCode", "700000",
                                "country", "Vietnam",
                                "isDefault", true))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private String registerCustomer(String prefix) throws Exception {
        return registerCustomerWithEmail(uniqueEmail(prefix));
    }

    private String registerCustomerWithEmail(String email) throws Exception {
        createdEmails.add(email);
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "Password123!",
                                "firstName", "Minh",
                                "lastName", "Customer"))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private String createAndLoginAdmin(String prefix) throws Exception {
        String email = uniqueEmail(prefix);
        String rawPassword = "AdminPassword123!";
        createdEmails.add(email);

        Role adminRole = roleRepository.findByCode(UserRole.ADMIN).orElseThrow();
        User admin = new User();
        admin.setRole(adminRole);
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode(rawPassword));
        admin.setFirstName("Truong");
        admin.setLastName("Admin");
        admin.setActive(true);
        userRepository.save(admin);

        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", rawPassword))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private String uniqueEmail(String prefix) {
        return prefix + "-" + uniqueSuffix() + "@prostore.test";
    }

    private String uniqueSuffix() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}


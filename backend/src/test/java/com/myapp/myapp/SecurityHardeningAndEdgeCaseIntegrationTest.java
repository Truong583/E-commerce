package com.myapp.myapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.myapp.myapp.model.Category;
import com.myapp.myapp.model.Order;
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
import com.myapp.myapp.security.AuthRateLimiter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
class SecurityHardeningAndEdgeCaseIntegrationTest {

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

    @Autowired
    private AuthRateLimiter authRateLimiter;

    private MockMvc mockMvc;
    private final List<String> createdEmails = new ArrayList<>();
    private final List<String> createdAuditEntityIds = new ArrayList<>();
    private final List<Long> createdProductIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        authRateLimiter.clearAll();
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @AfterEach
    void tearDown() {
        authRateLimiter.clearAll();
        transactionTemplate.executeWithoutResult(status -> {
            for (String entityId : createdAuditEntityIds) {
                auditLogRepository.deleteByEntityId(entityId);
            }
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
        createdAuditEntityIds.clear();
        createdProductIds.clear();
    }

    @Test
    void sqlInjectionPayloads_onCatalogSearchAndLogin_areNeutralizedSafely() throws Exception {
        MvcResult searchRes = mockMvc.perform(get("/api/products")
                        .param("keyword", "' OR '1'='1' --"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andReturn();

        assertThat(searchRes.getResponse().getContentAsString()).doesNotContain("SQL");

        String sqliEmail = "attacker+1@prostore.test";
        createdAuditEntityIds.add(sqliEmail);
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", sqliEmail,
                                "password", "' OR '1'='1"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void xssPayload_isNotRenderedAsHtml_andSecurityHeadersArePresent() throws Exception {
        MvcResult res = mockMvc.perform(get("/api/products")
                        .param("keyword", "<script>alert('xss')</script>"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
                .andExpect(header().string("Content-Security-Policy", containsString("default-src 'none'")))
                .andExpect(header().string("Permissions-Policy", containsString("geolocation=()")))
                .andReturn();

        assertThat(res.getResponse().getContentType()).contains(MediaType.APPLICATION_JSON_VALUE);
    }

    @Test
    void loginRateLimiter_blocksBruteForceWith429AndRetryAfter() throws Exception {
        String adminToken = createAndLoginAdmin("buoi8-rl-admin");
        String targetEmail = uniqueEmail("buoi8-rl-victim");
        registerCustomerWithEmail(targetEmail);
        createdAuditEntityIds.add(targetEmail);

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "email", targetEmail,
                                    "password", "WrongPass123!"))))
                    .andExpect(status().isUnauthorized());
        }

        // 6th consecutive failure -> 429 Too Many Requests + Retry-After header
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", targetEmail,
                                "password", "WrongPass123!"))))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(jsonPath("$.status").value(429));

        mockMvc.perform(get("/api/admin/audit-logs")
                        .param("action", "LOGIN_RATE_LIMITED")
                        .param("entityType", "AUTH")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].entityId", hasItem(targetEmail)));
    }

    @Test
    void catalogFilterEdgeCases_invalidPriceRangeReturns400() throws Exception {
        mockMvc.perform(get("/api/products")
                        .param("minPrice", "250.00")
                        .param("maxPrice", "50.00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void reportAndAuditEdgeCases_invertedDateRangeReturns400() throws Exception {
        String adminToken = createAndLoginAdmin("buoi8-date-admin");
        Instant future = Instant.now().plusSeconds(3600);
        Instant past = Instant.now().minusSeconds(3600);

        mockMvc.perform(get("/api/admin/reports/revenue")
                        .param("from", future.toString())
                        .param("to", past.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/admin/audit-logs")
                        .param("from", future.toString())
                        .param("to", past.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void cartEdgeCases_zeroOrNegativeQuantityAndEmptyCheckoutReturn400() throws Exception {
        String customerToken = registerCustomer("buoi8-cart-cust");
        long addressId = createAddress(customerToken);

        mockMvc.perform(post("/api/carts/me/items")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", 1,
                                "quantity", 0))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.quantity", notNullValue()));

        mockMvc.perform(post("/api/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "shippingAddressId", addressId,
                                "paymentMethod", "Stripe"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void adminProductEdgeCases_affiliateMissingUrlAndNegativePriceReturn400() throws Exception {
        String adminToken = createAndLoginAdmin("buoi8-prod-admin");
        Category category = categoryRepository.findBySlugIgnoreCase("menswear-style").orElseThrow();

        mockMvc.perform(post("/api/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("categoryId", category.getId()),
                                Map.entry("productType", "AFFILIATE"),
                                Map.entry("name", "Invalid Affiliate"),
                                Map.entry("slug", "invalid-aff-" + uniqueSuffix()),
                                Map.entry("brand", "ProStore"),
                                Map.entry("description", "Missing affiliateUrl"),
                                Map.entry("price", 49.00),
                                Map.entry("stockQuantity", 0),
                                Map.entry("imageUrl", "/images/sample-products/p1-1.jpg"),
                                Map.entry("merchant", "Shopee")))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("categoryId", category.getId()),
                                Map.entry("productType", "DIRECT"),
                                Map.entry("name", "Negative Price Item"),
                                Map.entry("slug", "neg-price-" + uniqueSuffix()),
                                Map.entry("brand", "ProStore"),
                                Map.entry("description", "Negative price rejected"),
                                Map.entry("price", -10.00),
                                Map.entry("stockQuantity", 5),
                                Map.entry("imageUrl", "/images/sample-products/p1-1.jpg")))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void orderEdgeCases_nonExistentOrderReturns404_andCustomerCannotAccessAdminReports() throws Exception {
        String customerToken = registerCustomer("buoi8-rbac-cust");

        mockMvc.perform(get("/api/orders/{id}", 99999999L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/admin/reports/top-products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void categoryService_singleQueryCountAndCacheEviction_updatesAfterProductMutation() throws Exception {
        String adminToken = createAndLoginAdmin("buoi8-cache-admin");
        Category category = categoryRepository.findBySlugIgnoreCase("menswear-style").orElseThrow();

        long initialCount = readCategoryCount("menswear-style");

        String tag = uniqueSuffix();
        MvcResult createRes = mockMvc.perform(post("/api/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("categoryId", category.getId()),
                                Map.entry("productType", "DIRECT"),
                                Map.entry("name", "Cache Evict Item " + tag),
                                Map.entry("slug", "cache-evict-" + tag),
                                Map.entry("brand", "ProStore"),
                                Map.entry("description", "Verifies category count cache eviction"),
                                Map.entry("price", 39.99),
                                Map.entry("stockQuantity", 5),
                                Map.entry("imageUrl", "/images/sample-products/p1-1.jpg"),
                                Map.entry("isFeatured", false)))))
                .andExpect(status().isCreated())
                .andReturn();
        createdProductIds.add(objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asLong());

        long updatedCount = readCategoryCount("menswear-style");
        assertThat(updatedCount).isEqualTo(initialCount + 1);
    }

    @Test
    void uploadEdgeCases_emptyFileAndPathTraversalFilenameRejected() throws Exception {
        String adminToken = createAndLoginAdmin("buoi8-upload-admin");

        MockMultipartFile emptyFile = new MockMultipartFile(
                "file",
                "empty.png",
                MediaType.IMAGE_PNG_VALUE,
                new byte[0]);

        mockMvc.perform(multipart("/api/admin/uploads/images")
                        .file(emptyFile)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/uploads/nonexistent-safe-name.png"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/uploads/..%2Fapplication.yaml"))
                .andExpect(status().is4xxClientError());

        // Plain SVG script disguised as image/png
        MockMultipartFile svgScript = new MockMultipartFile(
                "file",
                "xss.png",
                MediaType.IMAGE_PNG_VALUE,
                "<svg onload='alert(1)'/>".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/admin/uploads/images")
                        .file(svgScript)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isBadRequest());
    }

    private long readCategoryCount(String slug) throws Exception {
        MvcResult res = mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        for (JsonNode node : root) {
            if (slug.equals(node.get("slug").asText())) {
                return node.get("productCount").asLong();
            }
        }
        throw new AssertionError("Category slug not found: " + slug);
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


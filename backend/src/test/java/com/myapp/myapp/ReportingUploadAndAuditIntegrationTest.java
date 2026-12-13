package com.myapp.myapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
class ReportingUploadAndAuditIntegrationTest {

    private static Path tempUploadDir;

    @DynamicPropertySource
    static void registerStorageProperties(DynamicPropertyRegistry registry) throws IOException {
        if (tempUploadDir == null) {
            tempUploadDir = Files.createTempDirectory("prostore-buoi7-uploads-");
        }
        registry.add("app.storage.upload-dir", () -> tempUploadDir.toAbsolutePath().toString());
    }

    @AfterAll
    static void cleanupUploadDir() throws IOException {
        if (tempUploadDir != null && Files.exists(tempUploadDir)) {
            try (var stream = Files.walk(tempUploadDir)) {
                stream.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException ignored) {
                    }
                });
            }
        }
    }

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
    private final List<String> createdUnknownAuditEntityIds = new ArrayList<>();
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
            for (String entityId : createdUnknownAuditEntityIds) {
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
        createdUnknownAuditEntityIds.clear();
        createdProductIds.clear();
    }

    @Test
    void pagination_enforcesMaxCap50_andDeterministicTieBreakerOrder() throws Exception {
        String adminToken = createAndLoginAdmin("buoi7-page-admin");
        Category category = categoryRepository.findBySlugIgnoreCase("menswear-style").orElseThrow();

        // Clamp size=99999 -> 50 across products, admin orders, and admin audit logs
        mockMvc.perform(get("/api/products").param("size", "99999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(50));

        mockMvc.perform(get("/api/admin/orders").param("size", "99999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(50));

        mockMvc.perform(get("/api/admin/audit-logs").param("size", "99999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(50));

        // Create 4 products with identical unique price to test deterministic tie-breaker pagination
        BigDecimal tiePrice = new BigDecimal("777.77");
        String tag = uniqueSuffix();
        for (int i = 1; i <= 4; i++) {
            createProductAsAdmin(adminToken, Map.ofEntries(
                    Map.entry("categoryId", category.getId()),
                    Map.entry("productType", "DIRECT"),
                    Map.entry("name", "Tie Breaker Item " + i + " " + tag),
                    Map.entry("slug", "tie-item-" + i + "-" + tag),
                    Map.entry("brand", "ProStore"),
                    Map.entry("description", "Same price tie breaker test"),
                    Map.entry("price", tiePrice),
                    Map.entry("stockQuantity", 10),
                    Map.entry("imageUrl", "/images/sample-products/p1-1.jpg"),
                    Map.entry("isFeatured", false)));
        }

        MvcResult page0Res = mockMvc.perform(get("/api/products")
                        .param("keyword", tag)
                        .param("sort", "lowest")
                        .param("page", "0")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(4))
                .andReturn();

        MvcResult page1Res = mockMvc.perform(get("/api/products")
                        .param("keyword", tag)
                        .param("sort", "lowest")
                        .param("page", "1")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(4))
                .andReturn();

        JsonNode page0Items = objectMapper.readTree(page0Res.getResponse().getContentAsString()).get("content");
        JsonNode page1Items = objectMapper.readTree(page1Res.getResponse().getContentAsString()).get("content");

        Set<Long> seenIds = new LinkedHashSet<>();
        List<Long> orderedIds = new ArrayList<>();
        for (JsonNode item : page0Items) {
            seenIds.add(item.get("id").asLong());
            orderedIds.add(item.get("id").asLong());
        }
        for (JsonNode item : page1Items) {
            seenIds.add(item.get("id").asLong());
            orderedIds.add(item.get("id").asLong());
        }

        assertThat(orderedIds).hasSize(4);
        assertThat(seenIds).hasSize(4);
        assertThat(orderedIds).isSorted();
    }

    @Test
    void reportsAndCsvExport_computeSqlAggregationsAndEscapeRfc4180Safely() throws Exception {
        String adminToken = createAndLoginAdmin("buoi7-report-admin");
        String customerToken = registerCustomer("buoi7-report-cust");
        Category category = categoryRepository.findBySlugIgnoreCase("menswear-style").orElseThrow();
        long addressId = createAddress(customerToken);

        String tag = uniqueSuffix();
        String specialName = "=Keyboard, \"Pro\" Edition " + tag;
        long specialProductId = createProductAsAdmin(adminToken, Map.ofEntries(
                Map.entry("categoryId", category.getId()),
                Map.entry("productType", "DIRECT"),
                Map.entry("name", specialName),
                Map.entry("slug", "csv-special-" + tag),
                Map.entry("brand", "ProStore"),
                Map.entry("description", "Product with comma, quotes and formula prefix"),
                Map.entry("price", 120.00),
                Map.entry("stockQuantity", 20),
                Map.entry("imageUrl", "/images/sample-products/p1-1.jpg"),
                Map.entry("isFeatured", false)));

        long regularProductId = createProductAsAdmin(adminToken, Map.ofEntries(
                Map.entry("categoryId", category.getId()),
                Map.entry("productType", "DIRECT"),
                Map.entry("name", "Mouse Basic " + tag),
                Map.entry("slug", "csv-regular-" + tag),
                Map.entry("brand", "ProStore"),
                Map.entry("description", "Standard mouse"),
                Map.entry("price", 50.00),
                Map.entry("stockQuantity", 20),
                Map.entry("imageUrl", "/images/sample-products/p2-1.jpg"),
                Map.entry("isFeatured", false)));

        Instant reportFrom = Instant.now().minusSeconds(1);

        // Order 1 (PAID): 2 * 120.00 = 240.00 (+0 ship +15% tax 36.00 = 276.00)
        long paidOrderId = placeSingleProductOrder(customerToken, addressId, specialProductId, 2);
        mockMvc.perform(put("/api/orders/{id}/pay", paidOrderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isPaid").value(true));

        // Order 2 (PENDING, UNPAID): 1 * 50.00 = 50.00 (+10.00 ship + 15% tax 7.50 = 67.50)
        placeSingleProductOrder(customerToken, addressId, regularProductId, 1);

        // Order 3 (CANCELLED): 1 * 50.00 = 50.00 -> must be excluded from revenue & top-products
        long cancelledOrderId = placeSingleProductOrder(customerToken, addressId, regularProductId, 1);
        mockMvc.perform(post("/api/orders/{id}/cancel", cancelledOrderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        Instant reportTo = Instant.now().plusSeconds(10);

        // Non-admin blocked -> 403
        mockMvc.perform(get("/api/admin/reports/revenue")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        // Report 1: Revenue SQL aggregation
        mockMvc.perform(get("/api/admin/reports/revenue")
                        .param("from", reportFrom.toString())
                        .param("to", reportTo.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalOrders").value(2))
                .andExpect(jsonPath("$.paidOrders").value(1))
                .andExpect(jsonPath("$.grossRevenue").value(343.50))
                .andExpect(jsonPath("$.paidRevenue").value(276.00))
                .andExpect(jsonPath("$.averageOrderValue").value(171.75))
                .andExpect(jsonPath("$.dailyBreakdown[0].orderCount").value(2));

        // Report 2: Top products SQL aggregation
        mockMvc.perform(get("/api/admin/reports/top-products")
                        .param("from", reportFrom.toString())
                        .param("to", reportTo.toString())
                        .param("limit", "999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].productId").value(specialProductId))
                .andExpect(jsonPath("$[0].totalQuantitySold").value(2))
                .andExpect(jsonPath("$[0].totalRevenue").value(240.00))
                .andExpect(jsonPath("$[1].productId").value(regularProductId))
                .andExpect(jsonPath("$[1].totalQuantitySold").value(1))
                .andExpect(jsonPath("$[1].totalRevenue").value(50.00));

        // Report 3: Order status summary SQL aggregation
        mockMvc.perform(get("/api/admin/reports/order-status-summary")
                        .param("from", reportFrom.toString())
                        .param("to", reportTo.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].status", hasItem("PENDING")))
                .andExpect(jsonPath("$[*].status", hasItem("CANCELLED")));

        // CSV Export: Top products (must quote commas/quotes per RFC-4180 and neutralize '=')
        MvcResult topCsvRes = mockMvc.perform(get("/api/admin/reports/top-products/export")
                        .param("from", reportFrom.toString())
                        .param("to", reportTo.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, org.hamcrest.Matchers.containsString("text/csv")))
                .andReturn();

        String topCsv = topCsvRes.getResponse().getContentAsString(StandardCharsets.UTF_8);
        String expectedEscapedName = "\"'=Keyboard, \"\"Pro\"\" Edition " + tag + "\"";
        assertThat(topCsv).startsWith("product_id,product_name,total_quantity_sold,total_revenue,order_count\n");
        assertThat(topCsv).contains(expectedEscapedName);
        assertThat(topCsv).contains(regularProductId + ",Mouse Basic " + tag + ",1,50.00,1");

        // CSV Export: Revenue report
        MvcResult revCsvRes = mockMvc.perform(get("/api/admin/reports/revenue/export")
                        .param("from", reportFrom.toString())
                        .param("to", reportTo.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, org.hamcrest.Matchers.containsString("text/csv")))
                .andReturn();

        String revCsv = revCsvRes.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(revCsv).startsWith("date,order_count,paid_order_count,gross_revenue,paid_revenue\n");
        assertThat(revCsv).contains(",2,1,343.50,276.00");
    }

    @Test
    void fileUpload_acceptsValidPngMagicBytes_andRejectsDisguisedScriptsOrExe() throws Exception {
        String adminToken = createAndLoginAdmin("buoi7-upload-admin");
        String customerToken = registerCustomer("buoi7-upload-cust");

        byte[] validPngBytes = new byte[]{
                (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
                0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
        };
        MockMultipartFile validPng = new MockMultipartFile(
                "file",
                "../../traversal-test.png",
                MediaType.IMAGE_PNG_VALUE,
                validPngBytes);

        // Customer blocked -> 403
        mockMvc.perform(multipart("/api/admin/uploads/images")
                        .file(validPng)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        // Admin uploads real PNG -> 201 Created, UUID filename, stored outside classpath
        MvcResult uploadRes = mockMvc.perform(multipart("/api/admin/uploads/images")
                        .file(validPng)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contentType").value("image/png"))
                .andExpect(jsonPath("$.fileName").value(org.hamcrest.Matchers.endsWith(".png")))
                .andReturn();

        JsonNode uploadJson = objectMapper.readTree(uploadRes.getResponse().getContentAsString());
        String storedFileName = uploadJson.get("fileName").asText();
        String fileUrl = uploadJson.get("url").asText();
        assertThat(storedFileName).doesNotContain("..");
        assertThat(Files.exists(tempUploadDir.resolve(storedFileName))).isTrue();

        mockMvc.perform(get(fileUrl))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));

        // Fake JS script renamed to .png with image/png header -> 400 Bad Request
        MockMultipartFile disguisedJs = new MockMultipartFile(
                "file",
                "evil.png",
                MediaType.IMAGE_PNG_VALUE,
                "console.log('xss');".getBytes(StandardCharsets.UTF_8));

        long filesBeforeReject = countFilesInUploadDir();
        mockMvc.perform(multipart("/api/admin/uploads/images")
                        .file(disguisedJs)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // Fake Windows PE/EXE (MZ header) renamed to .png -> 400 Bad Request
        MockMultipartFile disguisedExe = new MockMultipartFile(
                "file",
                "payload.png",
                MediaType.IMAGE_PNG_VALUE,
                new byte[]{0x4D, 0x5A, (byte) 0x90, 0x00, 0x03, 0x00});

        mockMvc.perform(multipart("/api/admin/uploads/images")
                        .file(disguisedExe)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        assertThat(countFilesInUploadDir()).isEqualTo(filesBeforeReject);
    }

    @Test
    void auditLog_recordsFailedLoginsDespiteRollback_andSupportsFiltering() throws Exception {
        String adminToken = createAndLoginAdmin("buoi7-audit-admin");
        String customerEmail = uniqueEmail("buoi7-audit-user");
        registerCustomerWithEmail(customerEmail);

        String unknownEmail = uniqueEmail("buoi7-audit-unknown");
        createdUnknownAuditEntityIds.add(unknownEmail);

        // 1. Existing user with wrong password -> 401
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", customerEmail,
                                "password", "WrongPassword999!"))))
                .andExpect(status().isUnauthorized());

        // 2. Non-existent email -> 401
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", unknownEmail,
                                "password", "WrongPassword999!"))))
                .andExpect(status().isUnauthorized());

        User existingCustomer = userRepository.findByEmailIgnoreCase(customerEmail).orElseThrow();

        // Filter audit logs for existing user's LOGIN_FAILED (must survive UnauthorizedException rollback!)
        MvcResult userFailedRes = mockMvc.perform(get("/api/admin/audit-logs")
                        .param("action", "LOGIN_FAILED")
                        .param("entityType", "AUTH")
                        .param("actorUserId", existingCustomer.getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].action").value("LOGIN_FAILED"))
                .andExpect(jsonPath("$.content[0].metadata.email").value(customerEmail))
                .andExpect(jsonPath("$.content[0].metadata.reason").value("INVALID_CREDENTIALS"))
                .andReturn();

        assertThat(userFailedRes.getResponse().getContentAsString()).doesNotContain("WrongPassword999!");

        // Query all AUTH LOGIN_FAILED logs and verify unknown email entry also exists
        MvcResult allFailedRes = mockMvc.perform(get("/api/admin/audit-logs")
                        .param("action", "LOGIN_FAILED")
                        .param("entityType", "AUTH")
                        .param("size", "50")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].entityId", hasItem(unknownEmail)))
                .andReturn();

        assertThat(allFailedRes.getResponse().getContentAsString()).doesNotContain("WrongPassword999!");
    }

    private long countFilesInUploadDir() throws IOException {
        if (!Files.exists(tempUploadDir)) {
            return 0;
        }
        try (var stream = Files.list(tempUploadDir)) {
            return stream.count();
        }
    }

    private long placeSingleProductOrder(String customerToken, long addressId, long productId, int qty) throws Exception {
        mockMvc.perform(post("/api/carts/me/items")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", productId,
                                "quantity", qty))))
                .andExpect(status().isOk());

        MvcResult orderRes = mockMvc.perform(post("/api/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "shippingAddressId", addressId,
                                "paymentMethod", "Stripe"))))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(orderRes.getResponse().getContentAsString()).get("id").asLong();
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

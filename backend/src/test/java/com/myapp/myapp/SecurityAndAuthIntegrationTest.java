package com.myapp.myapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.myapp.myapp.model.Role;
import com.myapp.myapp.model.User;
import com.myapp.myapp.model.UserRole;
import com.myapp.myapp.repository.AddressRepository;
import com.myapp.myapp.repository.AuditLogRepository;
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
class SecurityAndAuthIntegrationTest {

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
    private AuditLogRepository auditLogRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private MockMvc mockMvc;
    private final List<String> createdEmails = new ArrayList<>();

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
                    userSessionRepository.deleteByUserId(user.getId());
                    addressRepository.deleteByUserId(user.getId());
                    userRepository.delete(user);
                });
            }
        });
        createdEmails.clear();
    }

    @Test
    void unauthenticatedRequests_return401WithApiErrorResponse() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.timestamp", notNullValue()))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.path").value("/api/users/me"));

        mockMvc.perform(get("/api/users/me/addresses"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void register_hashesPasswordWithBcrypt_setsHttpOnlyCookie_andHandlesValidationAndConflict() throws Exception {
        String email = uniqueEmail("cust-reg");
        String rawPassword = "SecretPassword123!";
        createdEmails.add(email);

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", rawPassword,
                                "firstName", "Minh",
                                "lastName", "Intern",
                                "phone", "0901234567"))))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("refresh_token=")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("SameSite=Lax")))
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.refreshToken", notNullValue()))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.email").value(email))
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).doesNotContain(rawPassword);

        User savedUser = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        assertThat(savedUser.getPasswordHash()).isNotEqualTo(rawPassword);
        assertThat(savedUser.getPasswordHash()).startsWith("$2");
        assertThat(passwordEncoder.matches(rawPassword, savedUser.getPasswordHash())).isTrue();

        // Duplicate email -> 409 Conflict (no SQL leakage)
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", rawPassword,
                                "firstName", "Minh",
                                "lastName", "Intern"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Email đã được sử dụng"));

        // Invalid payload -> 400 Bad Request with fieldErrors
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "not-an-email",
                                "password", "123",
                                "firstName", "",
                                "lastName", "Intern"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.email", notNullValue()))
                .andExpect(jsonPath("$.fieldErrors.password", notNullValue()))
                .andExpect(jsonPath("$.fieldErrors.firstName", notNullValue()));
    }

    @Test
    void rbacLayer1_customerBlockedFromAdminEndpoints_adminAllowed() throws Exception {
        AuthTokens customerTokens = registerCustomer("rbac-cust");
        AuthTokens adminTokens = createAndLoginAdmin("rbac-admin");

        mockMvc.perform(get("/api/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerTokens.accessToken()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.path").value("/api/admin/users"));

        mockMvc.perform(get("/api/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminTokens.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void ownershipLayer2_preventsIdorCrossUserAccess_allowsOwnerAndAdmin() throws Exception {
        AuthTokens customerA = registerCustomer("idor-a");
        AuthTokens customerB = registerCustomer("idor-b");
        AuthTokens admin = createAndLoginAdmin("idor-admin");

        // Customer A creates an address -> 201 Created
        MvcResult createResult = mockMvc.perform(post("/api/users/me/addresses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerA.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Nguyen Van A",
                                "street", "123 Le Loi",
                                "city", "Ho Chi Minh City",
                                "postalCode", "700000",
                                "country", "Vietnam",
                                "isDefault", true))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.isDefault").value(true))
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long addressId = createdJson.get("id").asLong();

        // Customer B (same role CUSTOMER) attempts IDOR GET & DELETE -> 403 Forbidden
        mockMvc.perform(get("/api/addresses/{id}", addressId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerB.accessToken()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.path").value("/api/addresses/" + addressId));

        mockMvc.perform(delete("/api/addresses/{id}", addressId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerB.accessToken()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Owner Customer A -> 200 OK
        mockMvc.perform(get("/api/addresses/{id}", addressId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerA.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(addressId));

        // Admin -> 200 OK
        mockMvc.perform(get("/api/addresses/{id}", addressId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(addressId));
    }

    @Test
    void refreshAndLogout_rotatesAndRevokesRefreshTokenSession() throws Exception {
        AuthTokens initial = registerCustomer("session-user");

        MvcResult refreshResult = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "refreshToken", initial.refreshToken()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.refreshToken", notNullValue()))
                .andReturn();

        JsonNode refreshedJson = objectMapper.readTree(refreshResult.getResponse().getContentAsString());
        String rotatedRefreshToken = refreshedJson.get("refreshToken").asText();
        String newAccessToken = refreshedJson.get("accessToken").asText();
        assertThat(rotatedRefreshToken).isNotEqualTo(initial.refreshToken());

        // Old refresh token is revoked after rotation
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "refreshToken", initial.refreshToken()))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // Logout revokes the rotated refresh token and clears cookie
        mockMvc.perform(post("/api/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + newAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "refreshToken", rotatedRefreshToken))))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));

        // Reusing revoked refresh token after logout -> 401
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "refreshToken", rotatedRefreshToken))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    private AuthTokens registerCustomer(String prefix) throws Exception {
        String email = uniqueEmail(prefix);
        createdEmails.add(email);

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "Password123!",
                                "firstName", "Test",
                                "lastName", "Customer"))))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return new AuthTokens(json.get("accessToken").asText(), json.get("refreshToken").asText());
    }

    private AuthTokens createAndLoginAdmin(String prefix) throws Exception {
        String email = uniqueEmail(prefix);
        String rawPassword = "AdminPassword123!";
        createdEmails.add(email);

        Role adminRole = roleRepository.findByCode(UserRole.ADMIN).orElseThrow();
        User admin = new User();
        admin.setRole(adminRole);
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode(rawPassword));
        admin.setFirstName("System");
        admin.setLastName("Admin");
        admin.setActive(true);
        userRepository.save(admin);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", rawPassword))))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return new AuthTokens(json.get("accessToken").asText(), json.get("refreshToken").asText());
    }

    private String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@prostore.test";
    }

    private record AuthTokens(String accessToken, String refreshToken) {
    }
}


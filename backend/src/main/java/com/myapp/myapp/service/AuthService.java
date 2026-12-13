package com.myapp.myapp.service;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;

import com.myapp.myapp.dto.auth.AuthResponse;
import com.myapp.myapp.dto.auth.AuthUserResponse;
import com.myapp.myapp.dto.auth.LoginRequest;
import com.myapp.myapp.dto.auth.RegisterRequest;
import com.myapp.myapp.exception.ConflictException;
import com.myapp.myapp.exception.TooManyRequestsException;
import com.myapp.myapp.exception.UnauthorizedException;
import com.myapp.myapp.model.Role;
import com.myapp.myapp.model.User;
import com.myapp.myapp.model.UserRole;
import com.myapp.myapp.model.UserSession;
import com.myapp.myapp.repository.RoleRepository;
import com.myapp.myapp.repository.UserRepository;
import com.myapp.myapp.repository.UserSessionRepository;
import com.myapp.myapp.security.AuthRateLimiter;
import com.myapp.myapp.security.AuthenticatedUser;
import com.myapp.myapp.security.JwtProperties;
import com.myapp.myapp.security.JwtService;
import com.myapp.myapp.security.OwnershipGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserSessionRepository userSessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final OwnershipGuard ownershipGuard;
    private final AuditLogService auditLogService;
    private final AuthRateLimiter authRateLimiter;

    @Transactional
    public AuthResponse register(RegisterRequest request, String userAgent, String ipAddress) {
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("Email đã được sử dụng");
        }

        Role customerRole = roleRepository.findByCode(UserRole.CUSTOMER)
                .orElseThrow(() -> new IllegalStateException("Role CUSTOMER chưa được khởi tạo"));

        User user = new User();
        user.setRole(customerRole);
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setPhone(StringUtils.hasText(request.phone()) ? request.phone().trim() : null);
        user.setActive(true);

        User savedUser = userRepository.save(user);
        return issueTokensAndSession(savedUser, userAgent, ipAddress);
    }

    @Transactional
    public AuthResponse login(LoginRequest request, String userAgent, String ipAddress) {
        String normalizedEmail = normalizeEmail(request.email());
        String safeIp = StringUtils.hasText(ipAddress) ? truncate(ipAddress, 64) : "unknown";
        String rateLimitKey = safeIp + ":" + normalizedEmail;

        try {
            authRateLimiter.checkAllowed(rateLimitKey);
        } catch (TooManyRequestsException ex) {
            auditLogService.recordInNewTransaction(
                    null,
                    "LOGIN_RATE_LIMITED",
                    "AUTH",
                    truncate(normalizedEmail, 64),
                    Map.of("email", normalizedEmail, "ipAddress", safeIp, "retryAfterSeconds", ex.getRetryAfterSeconds()));
            throw ex;
        }

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);

        if (user == null) {
            authRateLimiter.recordFailure(rateLimitKey);
            auditLogService.recordInNewTransaction(
                    null,
                    "LOGIN_FAILED",
                    "AUTH",
                    truncate(normalizedEmail, 64),
                    Map.of("email", normalizedEmail, "reason", "INVALID_CREDENTIALS", "ipAddress", safeIp));
            throw new UnauthorizedException("Email hoặc mật khẩu không đúng");
        }

        if (!user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            authRateLimiter.recordFailure(rateLimitKey);
            String reason = !user.isActive() ? "ACCOUNT_INACTIVE" : "INVALID_CREDENTIALS";
            auditLogService.recordInNewTransaction(
                    user.getId(),
                    "LOGIN_FAILED",
                    "AUTH",
                    user.getId().toString(),
                    Map.of("email", normalizedEmail, "reason", reason, "ipAddress", safeIp));
            throw new UnauthorizedException("Email hoặc mật khẩu không đúng");
        }

        authRateLimiter.recordSuccess(rateLimitKey);
        auditLogService.record(
                user,
                "LOGIN_SUCCESS",
                "AUTH",
                user.getId().toString(),
                Map.of("email", normalizedEmail, "ipAddress", safeIp));

        return issueTokensAndSession(user, userAgent, ipAddress);
    }

    @Transactional
    public AuthResponse refresh(String rawRefreshToken, String userAgent, String ipAddress) {
        if (!StringUtils.hasText(rawRefreshToken)) {
            throw new UnauthorizedException("Refresh token không hợp lệ hoặc đã hết hạn");
        }

        String tokenHash = jwtService.hashRefreshToken(rawRefreshToken.trim());
        UserSession session = userSessionRepository.findByRefreshTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Refresh token không hợp lệ hoặc đã hết hạn"));

        Instant now = Instant.now();
        User user = session.getUser();
        if (!session.isActive(now) || !user.isActive()) {
            throw new UnauthorizedException("Refresh token không hợp lệ hoặc đã bị thu hồi");
        }

        session.setRevokedAt(now);
        userSessionRepository.save(session);

        return issueTokensAndSession(user, userAgent, ipAddress);
    }

    @Transactional
    public void logout(AuthenticatedUser actor, String rawRefreshToken) {
        if (actor == null) {
            throw new UnauthorizedException("Vui lòng đăng nhập để tiếp tục");
        }
        if (!StringUtils.hasText(rawRefreshToken)) {
            return;
        }

        String tokenHash = jwtService.hashRefreshToken(rawRefreshToken.trim());
        userSessionRepository.findByRefreshTokenHash(tokenHash).ifPresent(session -> {
            ownershipGuard.requireOwnerOrAdmin(
                    actor,
                    session.getUser().getId(),
                    "Bạn không có quyền thu hồi phiên đăng nhập này");
            if (session.getRevokedAt() == null) {
                session.setRevokedAt(Instant.now());
                userSessionRepository.save(session);
            }
        });
    }

    private AuthResponse issueTokensAndSession(User user, String userAgent, String ipAddress) {
        AuthenticatedUser principal = AuthenticatedUser.from(user);
        String accessToken = jwtService.generateAccessToken(principal);
        String rawRefreshToken = jwtService.generateRawRefreshToken();

        UserSession session = new UserSession();
        session.setUser(user);
        session.setRefreshTokenHash(jwtService.hashRefreshToken(rawRefreshToken));
        session.setUserAgent(truncate(userAgent, 255));
        session.setIpAddress(truncate(ipAddress, 64));
        session.setExpiresAt(Instant.now().plusSeconds(jwtProperties.getRefreshTokenExpirationSeconds()));
        userSessionRepository.save(session);

        AuthUserResponse userDto = new AuthUserResponse(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getRoleCode());

        return new AuthResponse(
                accessToken,
                rawRefreshToken,
                "Bearer",
                jwtProperties.getAccessTokenExpirationSeconds(),
                userDto);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}


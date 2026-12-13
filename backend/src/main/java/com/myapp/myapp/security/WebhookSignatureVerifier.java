package com.myapp.myapp.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.myapp.myapp.exception.UnauthorizedException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class WebhookSignatureVerifier {

    private static final String HMAC_SHA256 = "HmacSHA256";
    private final byte[] secretBytes;

    public WebhookSignatureVerifier(WebhookProperties webhookProperties) {
        String secret = webhookProperties.getSecret();
        if (!StringUtils.hasText(secret)) {
            throw new IllegalStateException("app.security.webhook.secret không được để trống");
        }
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
    }

    public String sign(String rawBody) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(secretBytes, HMAC_SHA256));
            byte[] digest = mac.doFinal(rawBody.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Không thể tạo chữ ký HMAC-SHA256", ex);
        }
    }

    public void verify(String rawBody, String signatureHeader) {
        if (!StringUtils.hasText(rawBody) || !StringUtils.hasText(signatureHeader)) {
            throw new UnauthorizedException("Chữ ký webhook không hợp lệ");
        }
        String normalized = signatureHeader.trim();
        if (normalized.startsWith("sha256=")) {
            normalized = normalized.substring("sha256=".length());
        }
        String expected = sign(rawBody);
        boolean matches = MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                normalized.toLowerCase().getBytes(StandardCharsets.UTF_8));
        if (!matches) {
            throw new UnauthorizedException("Chữ ký webhook không hợp lệ");
        }
    }
}


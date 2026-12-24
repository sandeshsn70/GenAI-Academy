package com.genaiacademy.content;

import com.genaiacademy.config.AppProperties;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/** Short-lived HMAC token so the admin can preview a draft visualizer in an iframe. */
@Component
public class PreviewTokens {
    private final byte[] secret;

    public PreviewTokens(AppProperties props) {
        if (props.previewSecret() == null || props.previewSecret().isBlank()) {
            secret = new byte[32];
            new SecureRandom().nextBytes(secret);
        } else {
            secret = props.previewSecret().getBytes(StandardCharsets.UTF_8);
        }
    }

    public String issue(UUID asset) {
        long expires = Instant.now().plusSeconds(900).getEpochSecond();
        return expires + "." + sign(asset + ":" + expires);
    }

    public boolean valid(UUID asset, String token) {
        if (token == null) return false;
        String[] parts = token.split("\\.", 2);
        if (parts.length != 2) return false;
        try {
            long expires = Long.parseLong(parts[0]);
            return expires >= Instant.now().getEpochSecond()
                    && MessageDigest.isEqual(sign(asset + ":" + expires).getBytes(), parts[1].getBytes());
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private String sign(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}

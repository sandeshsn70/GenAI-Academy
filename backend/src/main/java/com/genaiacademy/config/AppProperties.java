package com.genaiacademy.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app")
public record AppProperties(Auth auth, List<String> corsOrigins, String contentBaseUrl, String previewSecret,
                            int rateLimitPerMinute, String timeZone, boolean seedSample, Storage storage,
                            Execution execution) {
    public record Auth(String mode, String adminUsername, String adminPassword,
                       String cognitoIssuer, String cognitoClientId,
                       String studentUsername, String studentPassword) {}
    public record Execution(String url, String token) {}
    public record Storage(String type, String localDir, String s3Bucket, String s3Region, long maxHtmlBytes) {}
}

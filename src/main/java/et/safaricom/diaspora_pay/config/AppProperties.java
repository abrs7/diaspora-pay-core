package et.safaricom.diaspora_pay.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Jwt jwt,
        Otp otp,
        Guardian guardian,
        Payments payments) {

    public record Jwt(
            String secret,
            String issuer,
            Duration accessTokenTtl,
            Duration refreshTokenTtl) {
    }

    public record Otp(
            Duration ttl,
            int length,
            int maxAttempts,
            boolean demoMode,
            String demoCode) {
    }

    public record Guardian(
            int riskThreshold,
            boolean tier2Enabled,
            String tier2BaseUrl,
            Duration tier2Timeout) {
    }

    public record Payments(
            Duration settlementDelay,
            String defaultCurrency) {
    }
}

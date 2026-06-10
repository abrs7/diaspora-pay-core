package et.safaricom.diaspora_pay.auth;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import et.safaricom.diaspora_pay.common.ApiException;
import et.safaricom.diaspora_pay.config.AppProperties;
import lombok.extern.slf4j.Slf4j;

/**
 * In-memory OTP store. The "send" step is mocked: in demo mode the code is
 * fixed (app.otp.demo-code) and always logged, so the flow is demo-able
 * without an SMS/voice gateway. Swap the log line for an SMS or voice-call
 * provider (audible OTP for blind users) in production.
 */
@Service
@Slf4j
public class OtpService {

    private record OtpEntry(String code, Instant expiresAt, int attempts) {
        OtpEntry withAttempt() {
            return new OtpEntry(code, expiresAt, attempts + 1);
        }
    }

    private final Map<String, OtpEntry> store = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final AppProperties.Otp otpProperties;

    public OtpService(AppProperties properties) {
        this.otpProperties = properties.otp();
    }

    public void requestOtp(String phoneNumber) {
        String code = otpProperties.demoMode() ? otpProperties.demoCode() : generateCode();
        Instant expiresAt = Instant.now().plus(otpProperties.ttl());
        store.put(phoneNumber, new OtpEntry(code, expiresAt, 0));

        // Mock delivery: production sends an audible OTP (voice call / SMS read by
        // the screen reader). For the demo, read it from the application log.
        log.info("[MOCK OTP DELIVERY] phone={} code={} expiresAt={}", phoneNumber, code, expiresAt);
    }

    public void verifyOtp(String phoneNumber, String code) {
        OtpEntry entry = store.get(phoneNumber);
        if (entry == null) {
            throw ApiException.unauthorized("No OTP requested for this phone number");
        }
        if (Instant.now().isAfter(entry.expiresAt())) {
            store.remove(phoneNumber);
            throw ApiException.unauthorized("OTP expired, please request a new one");
        }
        if (entry.attempts() >= otpProperties.maxAttempts()) {
            store.remove(phoneNumber);
            throw ApiException.unauthorized("Too many attempts, please request a new OTP");
        }
        if (!entry.code().equals(code)) {
            store.put(phoneNumber, entry.withAttempt());
            throw ApiException.unauthorized("Invalid OTP code");
        }
        store.remove(phoneNumber);
    }

    private String generateCode() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < otpProperties.length(); i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }
}

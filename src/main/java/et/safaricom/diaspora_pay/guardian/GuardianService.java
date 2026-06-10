package et.safaricom.diaspora_pay.guardian;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import et.safaricom.diaspora_pay.bill.Bill;
import et.safaricom.diaspora_pay.config.AppProperties;
import et.safaricom.diaspora_pay.payment.Payment;
import et.safaricom.diaspora_pay.payment.PaymentRepository;
import et.safaricom.diaspora_pay.payment.PaymentStatus;
import lombok.extern.slf4j.Slf4j;

/**
 * AI Guardian: runs inline in POST /payments.
 *
 * Tier-1: rule engine on the user's own payment history (this class).
 * Tier-2: optional call to the Python/FastAPI anomaly scorer; the higher of
 * the two scores wins. Tier-2 failures never block a payment — the rules
 * alone decide if the scorer is down (hackathon-safe degradation).
 */
@Service
@Slf4j
public class GuardianService {

    private record Rule(int score, String spokenMessage) {
    }

    private final PaymentRepository paymentRepository;
    private final AppProperties.Guardian guardianProperties;
    private final RestClient tier2Client;

    public GuardianService(PaymentRepository paymentRepository, AppProperties properties) {
        this.paymentRepository = paymentRepository;
        this.guardianProperties = properties.guardian();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(guardianProperties.tier2Timeout());
        this.tier2Client = RestClient.builder()
                .baseUrl(guardianProperties.tier2BaseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    public GuardianResult evaluate(String userId, Bill bill) {
        List<Payment> history = paymentRepository.findByUserIdAndBillType(userId, bill.getBillType()).stream()
                .filter(p -> p.getStatus() != PaymentStatus.FAILED)
                .toList();

        Rule topRule = null;
        int score = 5;
        String billLabel = bill.getBillType().getLabel().toLowerCase();

        // Rule: duplicate payment to the same account within 24 hours.
        boolean duplicate = history.stream().anyMatch(p ->
                p.getCustomerId().equals(bill.getCustomerId())
                        && p.getCreatedAt().isAfter(Instant.now().minus(Duration.ofHours(24))));
        if (duplicate) {
            Rule rule = new Rule(65, "You already paid this " + billLabel
                    + " bill for account " + spellOut(bill.getCustomerId()) + " in the last day.");
            score += rule.score();
            topRule = rule;
        }

        // Rule: amount significantly higher than the user's average for this bill type.
        if (!history.isEmpty()) {
            BigDecimal average = history.stream()
                    .map(Payment::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(history.size()), 2, RoundingMode.HALF_UP);
            if (bill.getAmount().compareTo(average.multiply(BigDecimal.valueOf(2))) > 0) {
                Rule rule = new Rule(55, "This amount is higher than your usual " + billLabel + " payments.");
                score += rule.score();
                if (topRule == null || rule.score() > topRule.score()) {
                    topRule = rule;
                }
            }
        } else {
            // First payment of this type: mild risk, silent unless combined with more.
            score += 25;
        }

        score = Math.min(score, 100);
        score = Math.max(score, tier2Score(userId, bill, history.size()));

        if (score >= guardianProperties.riskThreshold()) {
            String message = topRule != null
                    ? topRule.spokenMessage()
                    : "This payment looks unusual compared to your history.";
            return new GuardianResult(true, score, message + " Say yes to confirm.");
        }
        return GuardianResult.clean(score);
    }

    private int tier2Score(String userId, Bill bill, int historyCount) {
        if (!guardianProperties.tier2Enabled()) {
            return 0;
        }
        try {
            Map<String, Object> response = tier2Client.post()
                    .uri("/guardian/score")
                    .body(Map.of(
                            "userId", userId,
                            "billType", bill.getBillType().name(),
                            "customerId", bill.getCustomerId(),
                            "amount", bill.getAmount(),
                            "currency", bill.getCurrency(),
                            "historyCount", historyCount))
                    .retrieve()
                    .body(Map.class);
            if (response != null && response.get("riskScore") instanceof Number riskScore) {
                return Math.min(riskScore.intValue(), 100);
            }
        } catch (Exception ex) {
            log.warn("Guardian Tier-2 scorer unavailable, falling back to Tier-1 rules: {}", ex.getMessage());
        }
        return 0;
    }

    /** "12345" -> "1-2-3-4-5" so the screen reader spells it digit by digit. */
    private String spellOut(String customerId) {
        return String.join("-", customerId.split(""));
    }
}

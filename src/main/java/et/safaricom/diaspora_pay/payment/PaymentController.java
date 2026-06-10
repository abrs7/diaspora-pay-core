package et.safaricom.diaspora_pay.payment;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    public record PaymentRequest(
            @NotBlank String billId,
            @NotBlank String paymentMethodToken) {
    }

    public record GuardianResponse(boolean flagged, int riskScore, String spokenWarning) {
    }

    public record PaymentResponse(String paymentId, PaymentStatus status, GuardianResponse guardian) {

        static PaymentResponse from(Payment payment) {
            return new PaymentResponse(
                    payment.getId(),
                    payment.getStatus(),
                    new GuardianResponse(payment.isFlagged(), payment.getRiskScore(), payment.getSpokenWarning()));
        }
    }

    public record PaymentStatusResponse(String paymentId, PaymentStatus status) {
    }

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /** Initiates the payment; Guardian runs inline and rides back in the response. */
    @PostMapping
    public PaymentResponse initiate(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody PaymentRequest request) {
        Payment payment = paymentService.initiate(jwt.getSubject(), request.billId(), request.paymentMethodToken());
        return PaymentResponse.from(payment);
    }

    /** Called when Guardian flagged and the user said "yes" — releases the payment. */
    @PostMapping("/{paymentId}/confirm")
    public PaymentStatusResponse confirm(@AuthenticationPrincipal Jwt jwt,
            @PathVariable String paymentId) {
        Payment payment = paymentService.confirm(jwt.getSubject(), paymentId);
        return new PaymentStatusResponse(payment.getId(), payment.getStatus());
    }

    /** Poll status while Stripe -> M-PESA settles. */
    @GetMapping("/{paymentId}")
    public PaymentStatusResponse status(@AuthenticationPrincipal Jwt jwt,
            @PathVariable String paymentId) {
        Payment payment = paymentService.getStatus(jwt.getSubject(), paymentId);
        return new PaymentStatusResponse(payment.getId(), payment.getStatus());
    }
}

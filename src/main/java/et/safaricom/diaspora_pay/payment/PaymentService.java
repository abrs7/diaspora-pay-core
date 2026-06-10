package et.safaricom.diaspora_pay.payment;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import et.safaricom.diaspora_pay.bill.Bill;
import et.safaricom.diaspora_pay.bill.BillRepository;
import et.safaricom.diaspora_pay.common.ApiException;
import et.safaricom.diaspora_pay.config.AppProperties;
import et.safaricom.diaspora_pay.guardian.GuardianResult;
import et.safaricom.diaspora_pay.guardian.GuardianService;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BillRepository billRepository;
    private final GuardianService guardianService;
    private final AppProperties.Payments paymentsProperties;

    public PaymentService(PaymentRepository paymentRepository, BillRepository billRepository,
            GuardianService guardianService, AppProperties properties) {
        this.paymentRepository = paymentRepository;
        this.billRepository = billRepository;
        this.guardianService = guardianService;
        this.paymentsProperties = properties.payments();
    }

    @Transactional
    public Payment initiate(String userId, String billId, String paymentMethodToken) {
        Bill bill = billRepository.findByIdAndUserId(billId, userId)
                .orElseThrow(() -> ApiException.notFound("Bill not found"));

        GuardianResult guardian = guardianService.evaluate(userId, bill);

        Payment payment = Payment.create(userId, bill, paymentMethodToken);
        payment.setRiskScore(guardian.riskScore());
        payment.setFlagged(guardian.flagged());
        payment.setSpokenWarning(guardian.spokenWarning());

        if (guardian.flagged()) {
            payment.setStatus(PaymentStatus.PENDING_CONFIRMATION);
        } else {
            startProcessing(payment);
        }
        return paymentRepository.save(payment);
    }

    @Transactional
    public Payment confirm(String userId, String paymentId) {
        Payment payment = paymentRepository.findByIdAndUserId(paymentId, userId)
                .orElseThrow(() -> ApiException.notFound("Payment not found"));
        if (payment.getStatus() != PaymentStatus.PENDING_CONFIRMATION) {
            throw ApiException.conflict("Payment is not awaiting confirmation (status: "
                    + payment.getStatus() + ")");
        }
        startProcessing(payment);
        return paymentRepository.save(payment);
    }

    @Transactional
    public Payment getStatus(String userId, String paymentId) {
        Payment payment = paymentRepository.findByIdAndUserId(paymentId, userId)
                .orElseThrow(() -> ApiException.notFound("Payment not found"));

        // Simulated Stripe -> M-PESA settlement: PROCESSING flips to SETTLED
        // after the configured delay. Replaced by the Daraja callback in prod.
        if (payment.getStatus() == PaymentStatus.PROCESSING
                && payment.getProcessingStartedAt() != null
                && Instant.now().isAfter(payment.getProcessingStartedAt()
                        .plus(paymentsProperties.settlementDelay()))) {
            payment.setStatus(PaymentStatus.SETTLED);
            payment = paymentRepository.save(payment);
            log.info("Payment {} settled via simulated M-PESA Paybill", paymentId);
        }
        return payment;
    }

    private void startProcessing(Payment payment) {
        // Production: charge the Stripe token here, then trigger M-PESA Paybill.
        payment.setStatus(PaymentStatus.PROCESSING);
        payment.setProcessingStartedAt(Instant.now());
        log.info("Payment {} sent to gateway (simulated): {} {} to {}",
                payment.getId(), payment.getAmount(), payment.getCurrency(), payment.getPayeeName());
    }
}

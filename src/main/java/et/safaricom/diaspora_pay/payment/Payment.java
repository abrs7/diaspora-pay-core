package et.safaricom.diaspora_pay.payment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import et.safaricom.diaspora_pay.bill.Bill;
import et.safaricom.diaspora_pay.bill.BillType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "payments")
@Getter
@Setter
@NoArgsConstructor
public class Payment {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 36)
    private String userId;

    @Column(nullable = false, length = 36)
    private String billId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BillType billType;

    @Column(nullable = false)
    private String customerId;

    @Column(nullable = false)
    private String payeeName;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false)
    private String paymentMethodToken;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    private int riskScore;

    private boolean flagged;

    @Column(length = 500)
    private String spokenWarning;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant processingStartedAt;

    public static Payment create(String userId, Bill bill, String paymentMethodToken) {
        Payment payment = new Payment();
        payment.id = UUID.randomUUID().toString();
        payment.userId = userId;
        payment.billId = bill.getId();
        payment.billType = bill.getBillType();
        payment.customerId = bill.getCustomerId();
        payment.payeeName = bill.getPayeeName();
        payment.amount = bill.getAmount();
        payment.currency = bill.getCurrency();
        payment.paymentMethodToken = paymentMethodToken;
        payment.createdAt = Instant.now();
        return payment;
    }
}

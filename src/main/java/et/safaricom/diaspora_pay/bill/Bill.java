package et.safaricom.diaspora_pay.bill;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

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
@Table(name = "bills")
@Getter
@Setter
@NoArgsConstructor
public class Bill {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 36)
    private String userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BillType billType;

    @Column(nullable = false)
    private String customerId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false)
    private LocalDate dueDate;

    @Column(nullable = false)
    private String payeeName;

    @Column(nullable = false)
    private Instant createdAt;

    public static Bill create(String userId, BillType billType, String customerId,
            BigDecimal amount, String currency, LocalDate dueDate) {
        Bill bill = new Bill();
        bill.id = UUID.randomUUID().toString();
        bill.userId = userId;
        bill.billType = billType;
        bill.customerId = customerId;
        bill.amount = amount;
        bill.currency = currency;
        bill.dueDate = dueDate;
        bill.payeeName = billType.getPayeeName();
        bill.createdAt = Instant.now();
        return bill;
    }
}

package et.safaricom.diaspora_pay.payment;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import et.safaricom.diaspora_pay.bill.BillType;

public interface PaymentRepository extends JpaRepository<Payment, String> {

    Optional<Payment> findByIdAndUserId(String id, String userId);

    List<Payment> findByUserIdAndBillType(String userId, BillType billType);
}

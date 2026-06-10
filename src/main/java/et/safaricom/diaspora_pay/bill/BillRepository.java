package et.safaricom.diaspora_pay.bill;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BillRepository extends JpaRepository<Bill, String> {

    Optional<Bill> findByIdAndUserId(String id, String userId);
}

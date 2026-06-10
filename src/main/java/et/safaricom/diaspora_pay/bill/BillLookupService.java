package et.safaricom.diaspora_pay.bill;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

import org.springframework.stereotype.Service;

import et.safaricom.diaspora_pay.config.AppProperties;

/**
 * Mock utility-provider integration. Deterministic by (billType, customerId)
 * so repeated lookups of the same account return the same bill — which makes
 * the Guardian duplicate/amount rules demo-able. Replace with real utility
 * APIs (EthSwitch, Kenya Power, ...) in production.
 */
@Service
public class BillLookupService {

    private final BillRepository billRepository;
    private final String defaultCurrency;

    public BillLookupService(BillRepository billRepository, AppProperties properties) {
        this.billRepository = billRepository;
        this.defaultCurrency = properties.payments().defaultCurrency();
    }

    public Bill lookup(String userId, BillType billType, String customerId) {
        int seed = Math.floorMod(Objects.hash(billType, customerId), 100_000);
        BigDecimal amount = BigDecimal.valueOf(200 + seed % 1800).setScale(2);
        LocalDate dueDate = LocalDate.now().plusDays(1 + seed % 21);

        Bill bill = Bill.create(userId, billType, customerId, amount, defaultCurrency, dueDate);
        return billRepository.save(bill);
    }
}

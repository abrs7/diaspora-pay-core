package et.safaricom.diaspora_pay.bill;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@RestController
public class BillController {

    public record BillTypeResponse(String code, String label) {
    }

    public record BillLookupRequest(
            @NotNull BillType billType,
            @NotBlank String customerId) {
    }

    public record BillLookupResponse(
            String billId,
            BigDecimal amount,
            String currency,
            LocalDate dueDate,
            String payeeName) {
    }

    private final BillLookupService billLookupService;

    public BillController(BillLookupService billLookupService) {
        this.billLookupService = billLookupService;
    }

    /** Menu the app reads aloud; lets the list grow without an app release. */
    @GetMapping("/bill-types")
    public List<BillTypeResponse> billTypes() {
        return Arrays.stream(BillType.values())
                .map(type -> new BillTypeResponse(type.name(), type.getLabel()))
                .toList();
    }

    /** Verifies the account with the utility (mocked) and returns the amount to read back. */
    @PostMapping("/bills/lookup")
    public BillLookupResponse lookup(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody BillLookupRequest request) {
        Bill bill = billLookupService.lookup(jwt.getSubject(), request.billType(), request.customerId());
        return new BillLookupResponse(
                bill.getId(), bill.getAmount(), bill.getCurrency(), bill.getDueDate(), bill.getPayeeName());
    }
}

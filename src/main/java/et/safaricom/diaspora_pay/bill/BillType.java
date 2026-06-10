package et.safaricom.diaspora_pay.bill;

import lombok.Getter;

@Getter
public enum BillType {

    ELECTRICITY("Electricity", "Kenya Power"),
    WATER("Water", "Nairobi Water"),
    TV("TV Subscription", "DSTV Kenya"),
    INTERNET("Internet", "Safaricom Home Fibre"),
    SCHOOL_FEES("School Fees", "School Fees Office");

    private final String label;
    private final String payeeName;

    BillType(String label, String payeeName) {
        this.label = label;
        this.payeeName = payeeName;
    }
}

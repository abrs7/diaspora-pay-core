package et.safaricom.diaspora_pay.guardian;

public record GuardianResult(boolean flagged, int riskScore, String spokenWarning) {

    public static GuardianResult clean(int riskScore) {
        return new GuardianResult(false, riskScore, null);
    }
}

package lhm.model;

import lhm.ocl.Ocl;

/** A client's insurance policy. */
public final class InsurancePolicy {

    private final String policyNo;
    private final String insurerName;
    private final double coverLimit;
    private final double surchargeRate;
    private final Client client;

    public InsurancePolicy(String policyNo, String insurerName, double coverLimit, double surchargeRate,
                           Client client) {
        Ocl.inv("OCL-03", Double.isFinite(coverLimit) && coverLimit >= 0 && surchargeRate >= 0 && surchargeRate <= 1,
                "cover cannot be negative and the surcharge is between 0 and 1");
        this.policyNo = policyNo;
        this.insurerName = insurerName;
        this.coverLimit = coverLimit;
        this.surchargeRate = surchargeRate;
        this.client = client;
        client.addPolicy(this);
    }

    public double calculateCover(double total) {
        if (!(Double.isFinite(total) && total >= 0)) {
            throw new IllegalStateException("the total must be a number that is not negative");
        }
        double result = Math.min(total, coverLimit);
        Ocl.post("OCL-24", result == (total <= coverLimit ? total : coverLimit),
                "cover is capped at the limit");
        return result;
    }

    public double calculateSurcharge(ItemType type) {
        double result = type == ItemType.OPERATION ? surchargeRate : 0;
        return result;
    }

    public String getPolicyNo() { return policyNo; }
    public String getInsurerName() { return insurerName; }
    public Client getClient() { return client; }
}

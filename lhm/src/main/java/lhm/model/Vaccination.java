package lhm.model;

/** A vaccination with an administration fee. */
public class Vaccination extends TreatmentItem {

    public static final double ADMIN_FEE = 20.00;

    private final String vaccineName;

    public Vaccination(String itemId, String description, double cost, String vaccineName) {
        super(itemId, description, cost);
        this.vaccineName = vaccineName;
    }

    public String getVaccineName() { return vaccineName; }

    @Override
    public double getCost() { return getBaseCost() + ADMIN_FEE; }

    @Override
    public ItemType getType() { return ItemType.VACCINATION; }
}

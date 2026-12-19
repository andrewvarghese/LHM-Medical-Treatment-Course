package lhm.model;

/** A surgical operation. */
public class Operation extends TreatmentItem {

    public static final double THEATRE_FEE = 250.00;

    private final boolean theatreRequired;

    public Operation(String itemId, String description, double cost, boolean theatreRequired) {
        super(itemId, description, cost);
        this.theatreRequired = theatreRequired;
    }

    @Override
    public double getCost() { return getBaseCost() + (theatreRequired ? THEATRE_FEE : 0); }

    @Override
    public ItemType getType() { return ItemType.OPERATION; }
}

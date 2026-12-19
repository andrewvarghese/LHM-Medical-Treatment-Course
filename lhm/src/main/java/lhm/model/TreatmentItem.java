package lhm.model;

import lhm.ocl.Ocl;

/** One billable part of a treatment course. */
public abstract class TreatmentItem {

    private final String itemId;
    private final String description;
    private final double cost;

    protected TreatmentItem(String itemId, String description, double cost) {
        Ocl.inv("OCL-02", Double.isFinite(cost) && cost >= 0,
                "the cost of an item must be a number that is not negative");
        this.itemId = itemId;
        this.description = description;
        this.cost = cost;
    }

    public String getItemId() { return itemId; }
    public String getDescription() { return description; }
    protected double getBaseCost() { return cost; }

    public abstract double getCost();
    public abstract ItemType getType();
}

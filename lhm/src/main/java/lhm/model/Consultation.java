package lhm.model;

import lhm.ocl.Ocl;

/** A consultation or check-up, priced per 30 minutes. */
public class Consultation extends TreatmentItem {

    private final int durationMinutes;

    public Consultation(String itemId, String description, double ratePer30Minutes, int durationMinutes) {
        super(itemId, description, ratePer30Minutes);
        if (durationMinutes <= 0) {
            throw new IllegalArgumentException("a consultation must last more than zero minutes");
        }
        this.durationMinutes = durationMinutes;
    }

    @Override
    public double getCost() { return getBaseCost() * durationMinutes / 30.0; }

    @Override
    public ItemType getType() { return ItemType.CONSULTATION; }
}

package smartfood.service;

/** Computes the delivery fee separately from food prices and order surcharges. */
public interface DeliveryCostStrategy {
    /**
     * Quotes the delivery fee for a trip.
     *
     * @param distanceKm finite, nonnegative distance in kilometers
     * @return the fee in the currency of the order
     */
    double calculateCost(double distanceKm);
}
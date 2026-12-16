
package smartfood.service;

/**
 * Calculates a delivery fee at a fixed rate per kilometer.
 * Fractional kilometers are charged proportionally, with no minimum fee
 * or currency rounding. A zero rate or distance gives free delivery.
 *
 * <p>For example, a 2.5 km trip at 2 currency units per kilometer costs 5.</p>
 * <pre>{@code
 * DeliveryCostStrategy rate = new DistanceBasedDeliveryCostStrategy(2.0);
 * double fee = rate.calculateCost(2.5);
 * }</pre>
 *
 * @see DeliveryCostStrategy
 */
public class DistanceBasedDeliveryCostStrategy
        implements DeliveryCostStrategy {

    /** Charge for one kilometer in the currency used by the order. */
    private final double costPerKilometer;

    /**
     * Creates a delivery cost strategy with a fixed delivery rate.
     *
     * @param costPerKilometer finite, nonnegative rate per kilometer
     * @throws IllegalArgumentException if the rate is negative, infinite or NaN
     */
    public DistanceBasedDeliveryCostStrategy(double costPerKilometer) {
        if (Double.isNaN(costPerKilometer)
                || Double.isInfinite(costPerKilometer)
                || costPerKilometer < 0) {
            throw new IllegalArgumentException(
                    "Cost per kilometer must be a non-negative number");
        }

        this.costPerKilometer = costPerKilometer;
    }

    /**
     * Multiplies the delivery distance by the configured rate.
     *
     * @param distanceKm finite, nonnegative delivery distance in kilometers
     * @return the unrounded product of the distance and the rate, or positive infinity on overflow
     * @throws IllegalArgumentException if the distance is negative, infinite or NaN
     */
    @Override
    public double calculateCost(double distanceKm) {
        if (Double.isNaN(distanceKm)
                || Double.isInfinite(distanceKm)
                || distanceKm < 0) {
            throw new IllegalArgumentException(
                    "Distance must be a non-negative number");
        }

        return distanceKm * costPerKilometer;
    }

    /**
     * Returns the rate used for all deliveries priced by this instance.
     *
     * @return the charge per kilometer
     */
    public double getCostPerKilometer() {
        return costPerKilometer;
    }
}
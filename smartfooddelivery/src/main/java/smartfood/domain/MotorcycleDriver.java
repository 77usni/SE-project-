package smartfood.domain;

public class MotorcycleDriver extends Driver {

    private static final double DEFAULT_MAX_DISTANCE_KM = 25.0;
    private final double maxDeliveryDistanceKm;

    public MotorcycleDriver(int id, String name) {
        this(id, name, 0.0, 0.0, DEFAULT_MAX_DISTANCE_KM);
    }

    public MotorcycleDriver(
            int id,
            String name,
            double distanceToRestaurant,
            double speed) {
        this(id, name, distanceToRestaurant, speed,
                DEFAULT_MAX_DISTANCE_KM);
    }

    public MotorcycleDriver(
            int id,
            String name,
            double distanceToRestaurant,
            double speed,
            double maxDeliveryDistanceKm) {
        super(id, name, distanceToRestaurant, speed);

        if (Double.isNaN(maxDeliveryDistanceKm)
                || Double.isInfinite(maxDeliveryDistanceKm)
                || maxDeliveryDistanceKm < 0) {
            throw new IllegalArgumentException(
                    "Maximum delivery distance must be non-negative");
        }

        this.maxDeliveryDistanceKm = maxDeliveryDistanceKm;
    }

    @Override
    public DriverType getDriverType() {
        return DriverType.MOTORCYCLE;
    }

    @Override
    public boolean canDeliver(Order order) {
        return order != null
                && order.getDeliveryDistanceKm()
                <= maxDeliveryDistanceKm;
    }

    public double getMaxDeliveryDistanceKm() {
        return maxDeliveryDistanceKm;
    }
}
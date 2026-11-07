package smartfood.domain;

public class ElectricVehicleDriver extends Driver {

    private static final double DEFAULT_BATTERY_RANGE_KM = 30.0;
    private final double batteryRangeKm;

    public ElectricVehicleDriver(int id, String name) {
        this(id, name, 0.0, 0.0, DEFAULT_BATTERY_RANGE_KM);
    }

    public ElectricVehicleDriver(
            int id,
            String name,
            double distanceToRestaurant,
            double speed) {
        this(id, name, distanceToRestaurant, speed,
                DEFAULT_BATTERY_RANGE_KM);
    }

    public ElectricVehicleDriver(
            int id,
            String name,
            double distanceToRestaurant,
            double speed,
            double batteryRangeKm) {
        super(id, name, distanceToRestaurant, speed);

        if (Double.isNaN(batteryRangeKm)
                || Double.isInfinite(batteryRangeKm)
                || batteryRangeKm < 0) {
            throw new IllegalArgumentException(
                    "Battery range must be non-negative");
        }

        this.batteryRangeKm = batteryRangeKm;
    }

    @Override
    public DriverType getDriverType() {
        return DriverType.ELECTRIC_VEHICLE;
    }

    @Override
    public boolean canDeliver(Order order) {
        return order != null
                && order.getDeliveryDistanceKm() <= batteryRangeKm;
    }

    public double getBatteryRangeKm() {
        return batteryRangeKm;
    }
}
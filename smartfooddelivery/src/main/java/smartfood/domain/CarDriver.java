package smartfood.domain;

public class CarDriver extends Driver {

    private static final int DEFAULT_MAX_ORDER_UNITS = 10;
    private final int maxOrderUnits;

    public CarDriver(int id, String name) {
        this(id, name, 0.0, 0.0, DEFAULT_MAX_ORDER_UNITS);
    }

    public CarDriver(
            int id,
            String name,
            double distanceToRestaurant,
            double speed) {
        this(id, name, distanceToRestaurant, speed,
                DEFAULT_MAX_ORDER_UNITS);
    }

    public CarDriver(
            int id,
            String name,
            double distanceToRestaurant,
            double speed,
            int maxOrderUnits) {
        super(id, name, distanceToRestaurant, speed);

        if (maxOrderUnits < 0) {
            throw new IllegalArgumentException(
                    "Maximum order units cannot be negative");
        }

        this.maxOrderUnits = maxOrderUnits;
    }

    @Override
    public DriverType getDriverType() {
        return DriverType.CAR;
    }

    @Override
    public boolean canDeliver(Order order) {
        if (order == null) {
            return false;
        }

        int orderUnits = 0;

        for (OrderItem item : order.getItems()) {
            if (item == null || item.getQuantity() < 0) {
                return false;
            }

            orderUnits += item.getQuantity();

            if (orderUnits > maxOrderUnits) {
                return false;
            }
        }

        return true;
    }

    public int getMaxOrderUnits() {
        return maxOrderUnits;
    }
}
package smartfood.service;

import java.util.ArrayList;
import java.util.List;

import smartfood.domain.Driver;
import smartfood.domain.Order;

public class DriverAssignmentService {

    private final DriverSelectionStrategy strategy;

    public DriverAssignmentService(DriverSelectionStrategy strategy) {
        if (strategy == null) {
            throw new IllegalArgumentException("Strategy cannot be null");
        }

        this.strategy = strategy;
    }

    public Driver assignDriver(Order order, List<Driver> drivers) {
        if (order == null) {
            throw new IllegalArgumentException("Order cannot be null");
        }

        List<Driver> eligibleDrivers = new ArrayList<>();

        if (drivers != null) {
            for (Driver driver : drivers) {
                if (driver != null
                        && driver.isAvailable()
                        && driver.canDeliver(order)) {
                    eligibleDrivers.add(driver);
                }
            }
        }

        if (eligibleDrivers.isEmpty()) {
            throw new IllegalStateException(
                    "No eligible driver is available");
        }

        Driver driver = strategy.selectDriver(eligibleDrivers);

        if (driver == null || !eligibleDrivers.contains(driver)) {
            throw new IllegalStateException(
                    "No eligible driver is available");
        }

        order.assignDriver(driver);
        return driver;
    }
}
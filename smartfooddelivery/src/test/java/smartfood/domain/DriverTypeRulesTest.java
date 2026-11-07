package smartfood.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import smartfood.service.DistanceBasedDeliveryCostStrategy;
import smartfood.service.DriverAssignmentService;
import smartfood.service.FirstAvailableDriverStrategy;

public class DriverTypeRulesTest {

    @Test
    void testBicycleHasLimitedDeliveryDistance() {
        BicycleDriver driver = new BicycleDriver(1, "Ali");
        Order shortOrder = createOrder(1, 4.0);
        Order longOrder = createOrder(2, 6.0);

        assertTrue(driver.canDeliver(shortOrder));
        assertFalse(driver.canDeliver(longOrder));
    }

    @Test
    void testMotorcycleSupportsMediumDistance() {
        MotorcycleDriver driver = new MotorcycleDriver(2, "Omar");
        Order mediumOrder = createOrder(3, 20.0);
        Order longOrder = createOrder(4, 26.0);

        assertTrue(driver.canDeliver(mediumOrder));
        assertFalse(driver.canDeliver(longOrder));
    }

    @Test
    void testCarSupportsLargerOrders() {
        CarDriver driver = new CarDriver(3, "Sara");
        Order largerOrder = new Order(
                5,
                Arrays.asList(
                        new OrderItem(null, 4, 10.0),
                        new OrderItem(null, 5, 10.0)));
        Order oversizedOrder = new Order(
                6,
                Collections.singletonList(
                        new OrderItem(null, 11, 10.0)));

        assertTrue(driver.canDeliver(largerOrder));
        assertFalse(driver.canDeliver(oversizedOrder));
    }

    @Test
    void testElectricVehicleRequiresSufficientRange() {
        ElectricVehicleDriver driver =
                new ElectricVehicleDriver(4, "Lina");
        Order withinRange = createOrder(7, 25.0);
        Order beyondRange = createOrder(8, 31.0);

        assertTrue(driver.canDeliver(withinRange));
        assertFalse(driver.canDeliver(beyondRange));
    }

    @Test
    void testRejectsAssignmentToIneligibleDriver() {
        BicycleDriver bicycleDriver =
                new BicycleDriver(5, "Nour");
        Order order = createOrder(9, 7.0);
        DriverAssignmentService service =
                new DriverAssignmentService(
                        new FirstAvailableDriverStrategy());

        assertThrows(IllegalStateException.class,
                () -> service.assignDriver(
                        order, Arrays.asList(bicycleDriver)));

        assertTrue(bicycleDriver.isAvailable());
        assertEquals(null, order.getAssignedDriver());
    }

    @Test
    void testSelectsEligibleDriverAndSkipsIneligibleDriver() {
        BicycleDriver bicycleDriver =
                new BicycleDriver(6, "Ali");
        MotorcycleDriver motorcycleDriver =
                new MotorcycleDriver(7, "Omar");
        Order order = createOrder(10, 8.0);
        DriverAssignmentService service =
                new DriverAssignmentService(
                        new FirstAvailableDriverStrategy());

        Driver assignedDriver = service.assignDriver(
                order, Arrays.asList(bicycleDriver, motorcycleDriver));

        assertSame(motorcycleDriver, assignedDriver);
        assertFalse(motorcycleDriver.isAvailable());
        assertTrue(bicycleDriver.isAvailable());
    }

    private Order createOrder(int orderId, double distanceKm) {
        Order order = new Order(orderId, Collections.emptyList());
        order.calculateDeliveryCost(
                distanceKm,
                new DistanceBasedDeliveryCostStrategy(0.0));
        return order;
    }
}
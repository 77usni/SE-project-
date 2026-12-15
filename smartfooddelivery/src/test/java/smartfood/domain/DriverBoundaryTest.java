package smartfood.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DriverBoundaryTest {

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsInvalidTravelLimits(double limit) {
        assertThrows(IllegalArgumentException.class, () -> new BicycleDriver(1, "A", 1, 2, limit));
        assertThrows(IllegalArgumentException.class, () -> new MotorcycleDriver(2, "B", 1, 2, limit));
        assertThrows(IllegalArgumentException.class, () -> new ElectricVehicleDriver(3, "C", 1, 2, limit));
    }

    @Test
    void rejectsNegativeDriverAttributes() {
        assertThrows(IllegalArgumentException.class, () -> new Driver(1, "A", -1, 10));
        assertThrows(IllegalArgumentException.class, () -> new Driver(1, "A", 1, -10));
        assertThrows(IllegalArgumentException.class, () -> new CarDriver(1, "A", 1, 10, -1));
    }

    @Test
    void driversAcceptTheExactDistanceLimit() {
        BicycleDriver bike = new BicycleDriver(1, "Ali", 1, 10);
        MotorcycleDriver moto = new MotorcycleDriver(2, "Sara", 1, 30);
        ElectricVehicleDriver ev = new ElectricVehicleDriver(3, "Omar", 1, 50);
        assertEquals(5.0, bike.getMaxDeliveryDistanceKm());
        assertEquals(25.0, moto.getMaxDeliveryDistanceKm());
        assertEquals(30.0, ev.getBatteryRangeKm());
        checkLimit(bike, 5);
        checkLimit(moto, 25);
        checkLimit(ev, 30);
    }

    private void checkLimit(Driver driver, double limit) {
        Order order = new Order(1, Collections.singletonList(new OrderItem(null, 1, 10)));
        assertFalse(driver.canDeliver(null));
        order.calculateDeliveryCost(limit, km -> km);
        assertTrue(driver.canDeliver(order));
        order.calculateDeliveryCost(Math.nextUp(limit), km -> km);
        assertFalse(driver.canDeliver(order));
    }

    @Test
    void carChecksTotalUnitsAndRejectsMalformedOrders() {
        CarDriver car = new CarDriver(1, "Ali", 1, 30);
        assertEquals(10, car.getMaxOrderUnits());
        assertFalse(car.canDeliver(null));
        OrderItem six = new OrderItem(null, 6, 1);
        assertTrue(car.canDeliver(new Order(1, Arrays.asList(six, new OrderItem(null, 4, 1)))));
        assertFalse(car.canDeliver(new Order(2, Arrays.asList(six, six))));
        Order malformed = mock(Order.class);
        when(malformed.getItems()).thenReturn(Collections.singletonList(new OrderItem(null, -1, 1)));
        assertFalse(car.canDeliver(malformed));
        when(malformed.getItems()).thenReturn(Collections.singletonList(null));
        assertFalse(car.canDeliver(malformed));
    }

    @Test
    void releasedDriverCanBeAssignedAgain() {
        Driver driver = new Driver(7, "Sara");
        assertFalse(driver.canDeliver(null));
        driver.markBusy();
        assertThrows(IllegalStateException.class, driver::markBusy);
        driver.markAvailable();
        assertTrue(driver.isAvailable());
        Order order = new Order(1, Collections.emptyList());
        order.assignDriver(driver);
        assertEquals(7, order.getAssignedDriver().getId());
        assertEquals("Sara", order.getAssignedDriver().getName());
        assertFalse(driver.isAvailable());
    }
}

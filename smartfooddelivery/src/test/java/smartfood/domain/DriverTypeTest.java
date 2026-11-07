package smartfood.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

public class DriverTypeTest {

    @Test
    void testDriverTypes() {
        assertEquals(
                DriverType.BICYCLE,
                new BicycleDriver(1, "Ali").getDriverType());
        assertEquals(
                DriverType.MOTORCYCLE,
                new MotorcycleDriver(2, "Omar").getDriverType());
        assertEquals(
                DriverType.CAR,
                new CarDriver(3, "Sara").getDriverType());
        assertEquals(
                DriverType.ELECTRIC_VEHICLE,
                new ElectricVehicleDriver(4, "Lina").getDriverType());
    }

    @Test
    void testDriverTypesCanBeHandledPolymorphically() {
        List<Driver> drivers = Arrays.asList(
                new BicycleDriver(1, "Ali"),
                new MotorcycleDriver(2, "Omar"),
                new CarDriver(3, "Sara"),
                new ElectricVehicleDriver(4, "Lina"));

        assertEquals(4, drivers.size());
        assertEquals(DriverType.BICYCLE,
                drivers.get(0).getDriverType());
        assertEquals(DriverType.MOTORCYCLE,
                drivers.get(1).getDriverType());
        assertEquals(DriverType.CAR,
                drivers.get(2).getDriverType());
        assertEquals(DriverType.ELECTRIC_VEHICLE,
                drivers.get(3).getDriverType());

        for (Driver driver : drivers) {
            assertTrue(driver instanceof Driver);
        }
    }

    @Test
    void testOriginalDriverRemainsGeneric() {
        Driver driver = new Driver(5, "Ahmad");

        assertEquals(DriverType.GENERIC, driver.getDriverType());
        assertTrue(driver.isAvailable());
    }

    @Test
    void testDriverSubclassesKeepDistanceAndSpeed() {
        MotorcycleDriver driver =
                new MotorcycleDriver(6, "Nour", 8.0, 35.0);

        assertEquals(8.0, driver.getDistanceToRestaurant(), 0.001);
        assertEquals(35.0, driver.getSpeed(), 0.001);
    }
}
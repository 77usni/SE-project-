package smartfood.service;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import smartfood.domain.Driver;

class DriverSelectionBoundaryTest {

    private final Driver busy = new Driver(1, "Busy", 0, 100);
    private final Driver first = new Driver(2, "Ali", 2, 50);
    private final Driver second = new Driver(3, "Sara", 3, 40);

    @Test
    void selectionStrategiesSkipMissingAndBusyCandidates() {
        busy.markBusy();
        for (DriverSelectionStrategy strategy : Arrays.asList(new NearestDriverStrategy(),
                new FastestDriverStrategy(), new FirstAvailableDriverStrategy())) {
            assertNull(strategy.selectDriver(Arrays.asList(null, busy)));
            assertSame(first, strategy.selectDriver(Arrays.asList(null, busy, first, second)));
        }
    }
}

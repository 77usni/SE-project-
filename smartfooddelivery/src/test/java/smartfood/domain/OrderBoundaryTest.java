package smartfood.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class OrderBoundaryTest {

    private final List<OrderItem> items = Collections.singletonList(new OrderItem(null, 2, 10));
    private final Order order = new Order(1, items);
    private final user customer = new user(1, "Ali", "ali@example.org", "test", "CUSTOMER");

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectedChargesLeavePreviousQuoteIntact(double invalid) {
        order.calculateDeliveryCost(3, km -> 2 * km);
        order.applyPricingStrategy(base -> base / 2);
        assertThrows(IllegalArgumentException.class, () -> order.calculateDeliveryCost(invalid, km -> 1));
        assertThrows(IllegalArgumentException.class, () -> order.calculateDeliveryCost(5, km -> invalid));
        assertThrows(IllegalArgumentException.class, () -> order.applyPricingStrategy(base -> invalid));
        assertThrows(IllegalArgumentException.class, () -> new ExpressOrder(2, items, customer, invalid));
        assertEquals(3.0, order.getDeliveryDistanceKm());
        assertEquals(6.0, order.getDeliveryCost());
        assertEquals(13.0, order.getTotal());
        order.calculateDeliveryCost(4, km -> 2 * km);
        assertEquals(14.0, order.getTotal());
    }
}

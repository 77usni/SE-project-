package smartfood.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PricingValidationTest {

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY})
    void invalidRatesAreRejected(double rate) {
        assertThrows(IllegalArgumentException.class, () -> new DistanceBasedDeliveryCostStrategy(rate));
        assertThrows(IllegalArgumentException.class, () -> new ExpressDeliveryPricingStrategy(rate));
        assertThrows(IllegalArgumentException.class, () -> new PeakHourPricingStrategy(rate));
        assertThrows(IllegalArgumentException.class, () -> new PromotionalPricingStrategy(rate));
    }
}

package smartfood.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PaymentValidationTest {

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void rejectsInvalidAmountsOnBothPaymentPaths(double invalid) {
        assertThrows(IllegalArgumentException.class, () -> Payment.completed(1, invalid, 20));
        assertThrows(IllegalArgumentException.class, () -> Payment.failed(1, 20, invalid));
    }

    @Test
    void requiresPositiveOrderId() {
        assertThrows(IllegalArgumentException.class, () -> Payment.completed(0, 20, 20));
        assertThrows(IllegalArgumentException.class, () -> Payment.failed(-1, 20, 10));
    }

    @Test
    void statusMustAgreeWithCashReceived() {
        assertThrows(IllegalArgumentException.class, () -> Payment.completed(1, 20, 19.99));
        assertThrows(IllegalArgumentException.class, () -> Payment.failed(1, 20, 20));
        assertThrows(IllegalArgumentException.class, () -> Payment.failed(1, 20, 21));
        assertEquals(PaymentStatus.COMPLETED, Payment.completed(1, 0, 0).getStatus());
    }
}

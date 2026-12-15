package smartfood.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ScheduledOrderClockTest {

    private final Clock clock = mock(Clock.class);
    private final LocalDateTime now = LocalDateTime.of(2025, 1, 1, 0, 0);

    @BeforeEach
    void setLocalMidnight() {
        when(clock.instant()).thenReturn(Instant.parse("2024-12-31T22:00:00Z"));
        when(clock.getZone()).thenReturn(ZoneOffset.ofHours(2));
    }

    @Test
    void rejectsPastTimeAcrossYearBoundary() {
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduledOrder(clock, 1, Collections.emptyList(), now.minusNanos(1)));
        verify(clock).instant();
    }

    @Test
    void rejectsExactCurrentTime() {
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduledOrder(clock, 2, Collections.emptyList(), now));
        verify(clock).instant();
    }

    @Test
    void acceptsFirstInstantInTheFuture() {
        LocalDateTime delivery = now.plusNanos(1);
        ScheduledOrder order = new ScheduledOrder(clock, 3, Collections.emptyList(), delivery);
        assertEquals(delivery, order.getScheduledDeliveryTime());
        verify(clock).instant();
    }

    @Test
    void customerOrderUsesSameTimeBoundary() {
        user customer = new user(4, "Customer", "customer@example.org", "test", "CUSTOMER");
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduledOrder(clock, 4, Collections.emptyList(), customer, now));
        ScheduledOrder order = new ScheduledOrder(clock, 5, Collections.emptyList(),
                customer, now.plusMinutes(1));
        assertSame(customer, order.getCustomer());
        assertEquals(now.plusMinutes(1), order.getScheduledDeliveryTime());
    }
}

package smartfood.domain;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

public class ScheduledOrder extends Order {

    private final LocalDateTime scheduledDeliveryTime;

    public ScheduledOrder(int id, List<OrderItem> items, user customer,
            DeliveryDetails delivery, LocalDateTime time) {
        super(id, items, customer, delivery);
        this.scheduledDeliveryTime = validateFutureTime(time, Clock.systemDefaultZone());
    }

    public ScheduledOrder(
            int orderId,
            List<OrderItem> items,
            LocalDateTime scheduledDeliveryTime) {
        this(Clock.systemDefaultZone(), orderId, items, scheduledDeliveryTime);
    }

    ScheduledOrder(Clock clock, int orderId, List<OrderItem> items,
            LocalDateTime scheduledDeliveryTime) {
        super(orderId, items);
        this.scheduledDeliveryTime =
                validateFutureTime(scheduledDeliveryTime, clock);
    }

    public ScheduledOrder(
            int orderId,
            List<OrderItem> items,
            user customer,
            LocalDateTime scheduledDeliveryTime) {
        this(Clock.systemDefaultZone(), orderId, items, customer, scheduledDeliveryTime);
    }

    ScheduledOrder(Clock clock, int orderId, List<OrderItem> items,
            user customer, LocalDateTime scheduledDeliveryTime) {
        super(orderId, items, customer);
        this.scheduledDeliveryTime =
                validateFutureTime(scheduledDeliveryTime, clock);
    }

    private static LocalDateTime validateFutureTime(LocalDateTime time, Clock clock) {
        if (time == null || !time.isAfter(LocalDateTime.now(clock))) {
            throw new IllegalArgumentException(
                    "Scheduled delivery time must be in the future");
        }

        return time;
    }

    @Override
    public OrderType getOrderType() {
        return OrderType.SCHEDULED;
    }

    public LocalDateTime getScheduledDeliveryTime() {
        return scheduledDeliveryTime;
    }
}
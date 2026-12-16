package smartfood.domain;

import java.util.List;

public class StandardOrder extends Order {

    public StandardOrder(int id, List<OrderItem> items, user customer,
            DeliveryDetails delivery) {
        super(id, items, customer, delivery);
    }

    public StandardOrder(int orderId, List<OrderItem> items) {
        super(orderId, items);
    }

    public StandardOrder(
            int orderId,
            List<OrderItem> items,
            user customer) {
        super(orderId, items, customer);
    }

    @Override
    public OrderType getOrderType() {
        return OrderType.STANDARD;
    }
}
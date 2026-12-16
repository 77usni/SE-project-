package smartfood.domain;

import java.util.Collections;
import java.util.List;

public final class OrderFixtures {
    private static final Restaurant KITCHEN = new Restaurant(1, "Kitchen", true);

    private OrderFixtures() {
    }

    public static OrderItem item(int quantity, double price) {
        Meal meal = new Meal(1, "Lunch", "Test meal");
        RestaurantMenuItem menu = new RestaurantMenuItem(1, KITCHEN, meal, price, true);
        return new OrderItem(menu, quantity, price);
    }

    public static List<OrderItem> items() {
        return Collections.singletonList(item(1, 10));
    }
}

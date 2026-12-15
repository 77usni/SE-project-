package smartfood.service;

import java.util.HashSet;
import java.util.Set;

import smartfood.domain.Driver;
import smartfood.domain.OrderItem;
import smartfood.domain.RestaurantMenuItem;
import smartfood.domain.Order;
import smartfood.domain.OrderStatus;
import smartfood.domain.OrderStatusObserver;
import smartfood.domain.Restaurant;
import smartfood.domain.user;

public class OrderNotificationObserver
        implements OrderStatusObserver {

    private final NotificationService notificationService;

    public OrderNotificationObserver(
            NotificationService notificationService) {

        if (notificationService == null) {
            throw new IllegalArgumentException(
                    "Notification service cannot be null");
        }

        this.notificationService = notificationService;
    }

    @Override
    public void onStatusChanged(
            Order order,
            OrderStatus previousStatus,
            OrderStatus newStatus) {

        notificationService.notifyStatusChanged(
                order, previousStatus, newStatus);

        if (newStatus == OrderStatus.CONFIRMED || newStatus == OrderStatus.CANCELLED) {
            notifyRestaurants(order, newStatus);
        }

        Driver driver = order.getAssignedDriver();
        if (driver != null && (newStatus == OrderStatus.READY
                || newStatus == OrderStatus.CANCELLED)) {
            notificationService.notifyDriverOrderStatus(driver, order, newStatus);
        }

        user customer = order.getCustomer();
        if (customer != null && (newStatus == OrderStatus.OUT_FOR_DELIVERY
                || newStatus == OrderStatus.DELIVERED)) {
            notificationService.notifyCustomerDeliveryStatus(
                    customer, order, newStatus);
        }
    }

    private void notifyRestaurants(Order order, OrderStatus status) {
        Set<Integer> notifiedIds = new HashSet<>();
        for (OrderItem item : order.getItems()) {
            RestaurantMenuItem menuItem = item.getMenuItem();
            Restaurant restaurant = menuItem == null ? null : menuItem.getRestaurant();
            if (restaurant != null && notifiedIds.add(restaurant.getId())) {
                notificationService.notifyRestaurantOrderStatus(restaurant, order, status);
            }
        }
    }

    @Override
    public void onDriverAssigned(Order order, Driver driver) {
        notificationService.notifyDriverAssignment(driver, order);
        user customer = order.getCustomer();

        if (customer != null) {
            notificationService.notifyDriverAssigned(
                    customer, order, driver);
        }
    }
}
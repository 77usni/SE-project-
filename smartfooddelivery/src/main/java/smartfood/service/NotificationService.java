package smartfood.service;

import smartfood.domain.Driver;
import smartfood.domain.Order;
import smartfood.domain.OrderStatus;
import smartfood.domain.Restaurant;
import smartfood.domain.user;

public interface NotificationService {

    void notifyStatusChanged(
            Order order,
            OrderStatus previousStatus,
            OrderStatus newStatus);

    void notifyDriverAssigned(
            user customer,
            Order order,
            Driver driver);

    void notifyRestaurantOrderStatus(
            Restaurant restaurant,
            Order order,
            OrderStatus status);

    void notifyDriverAssignment(Driver driver, Order order);

    void notifyDriverOrderStatus(
            Driver driver,
            Order order,
            OrderStatus status);

    void notifyCustomerDeliveryStatus(
            user customer,
            Order order,
            OrderStatus status);
}
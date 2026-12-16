package smartfood.service;

import java.util.logging.Logger;

import smartfood.domain.Driver;
import smartfood.domain.Order;
import smartfood.domain.OrderStatus;
import smartfood.domain.Restaurant;
import smartfood.domain.user;

/** Local notifications for the console application. No external messages are sent. */
final class LoggingNotificationService implements NotificationService {
    private static final Logger LOG = Logger.getLogger(LoggingNotificationService.class.getName());

    @Override
    public void notifyStatusChanged(Order order, OrderStatus previous, OrderStatus current) {
        LOG.info(() -> "Order " + order.getOrderId() + " changed from " + previous + " to " + current);
    }

    @Override
    public void notifyDriverAssigned(user customer, Order order, Driver driver) {
        LOG.info(() -> "Customer " + customer.getId() + " order " + order.getOrderId()
                + " assigned to driver " + driver.getId());
    }

    @Override
    public void notifyRestaurantOrderStatus(Restaurant restaurant, Order order, OrderStatus status) {
        LOG.info(() -> "Restaurant " + restaurant.getId() + " order " + order.getOrderId() + " " + status);
    }

    @Override
    public void notifyDriverAssignment(Driver driver, Order order) {
        LOG.info(() -> "Driver " + driver.getId() + " assigned order " + order.getOrderId());
    }

    @Override
    public void notifyDriverOrderStatus(Driver driver, Order order, OrderStatus status) {
        LOG.info(() -> "Driver " + driver.getId() + " order " + order.getOrderId() + " " + status);
    }

    @Override
    public void notifyCustomerDeliveryStatus(user customer, Order order, OrderStatus status) {
        LOG.info(() -> "Customer " + customer.getId() + " order " + order.getOrderId() + " " + status);
    }
}

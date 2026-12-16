package smartfood.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import smartfood.domain.Driver;
import smartfood.domain.Meal;
import smartfood.domain.Order;
import smartfood.domain.OrderItem;
import smartfood.domain.OrderStatus;
import smartfood.domain.Restaurant;
import smartfood.domain.RestaurantMenuItem;
import smartfood.domain.user;

class RestaurantDriverNotificationTest {

    private final NotificationService notifications = mock(NotificationService.class);
    private final OrderNotificationObserver observer = new OrderNotificationObserver(notifications);
    private final Restaurant kitchen = new Restaurant(1, "Kitchen", true);
    private final Driver driver = new Driver(2, "Omar");

    private OrderItem item(int id, Restaurant restaurant) {
        Meal meal = new Meal(id, "Meal " + id, "");
        RestaurantMenuItem menu = new RestaurantMenuItem(id, restaurant, meal, 15.0, true);
        return new OrderItem(menu, 1, menu.getPrice());
    }

    @Test
    void confirmsOncePerRestaurantEvenWithoutCustomer() {
        Order order = new Order(1, Arrays.asList(item(1, kitchen), item(2, kitchen)));
        order.addStatusObserver(observer);
        order.confirm();

        verify(notifications).notifyStatusChanged(order, OrderStatus.PENDING, OrderStatus.CONFIRMED);
        verify(notifications).notifyRestaurantOrderStatus(kitchen, order, OrderStatus.CONFIRMED);
        verifyNoMoreInteractions(notifications);
    }

    @Test
    void cancellationReachesRestaurantAndAssignedDriver() {
        Order order = new Order(2, Collections.singletonList(item(1, kitchen)));
        order.assignDriver(driver);
        order.addStatusObserver(observer);
        order.cancel();

        verify(notifications).notifyStatusChanged(order, OrderStatus.PENDING, OrderStatus.CANCELLED);
        verify(notifications).notifyRestaurantOrderStatus(kitchen, order, OrderStatus.CANCELLED);
        verify(notifications).notifyDriverOrderStatus(driver, order, OrderStatus.CANCELLED);
        verifyNoMoreInteractions(notifications);
    }

    @Test
    void assignmentReachesBothCustomerAndDriver() {
        user customer = new user(5, "Sara", "sara@example.org", "test", "CUSTOMER");
        Order order = new Order(3, Collections.singletonList(item(1, kitchen)), customer);
        order.addStatusObserver(observer);
        order.assignDriver(driver);

        verify(notifications).notifyDriverAssignment(driver, order);
        verify(notifications).notifyDriverAssigned(customer, order, driver);
        verifyNoMoreInteractions(notifications);
    }

    @Test
    void driverGetsAssignmentAndPickupNoticeWithoutCustomer() {
        Order order = new Order(4, Collections.singletonList(item(1, kitchen)));
        order.confirm();
        order.startPreparing();
        order.addStatusObserver(observer);
        order.assignDriver(driver);
        order.markReady();

        verify(notifications).notifyDriverAssignment(driver, order);
        verify(notifications).notifyStatusChanged(order, OrderStatus.PREPARING, OrderStatus.READY);
        verify(notifications).notifyDriverOrderStatus(driver, order, OrderStatus.READY);
        verifyNoMoreInteractions(notifications);
    }

    @Test
    void missingRestaurantAndDriverStillAllowStatusNotification() {
        Order order = mock(Order.class);
        org.mockito.Mockito.when(order.getItems()).thenReturn(
                Arrays.asList(new OrderItem(null, 1, 10), item(2, null)));
        observer.onStatusChanged(order, OrderStatus.PENDING, OrderStatus.CANCELLED);

        verify(notifications).notifyStatusChanged(order, OrderStatus.PENDING, OrderStatus.CANCELLED);
        verifyNoMoreInteractions(notifications);
    }

    @Test
    void rejectedDriverReplacementDoesNotNotifyAnyone() {
        Order order = new Order(6, Collections.singletonList(item(1, kitchen)));
        order.assignDriver(driver);
        order.addStatusObserver(observer);
        Driver replacement = new Driver(3, "Ali");

        assertThrows(IllegalStateException.class, () -> order.assignDriver(replacement));
        verifyNoInteractions(notifications);
    }

    @Test
    void removedObserverReceivesNeitherAssignmentNorCancellation() {
        Order order = new Order(7, Collections.singletonList(item(1, kitchen)));
        order.addStatusObserver(observer);
        order.removeStatusObserver(observer);
        order.assignDriver(driver);
        order.cancel();

        verifyNoInteractions(notifications);
    }
}

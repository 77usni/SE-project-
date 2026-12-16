package smartfood.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import smartfood.domain.BicycleDriver;
import smartfood.domain.DeliveryDetails;
import smartfood.domain.Driver;
import smartfood.domain.ExpressOrder;
import smartfood.domain.Meal;
import smartfood.domain.Order;
import smartfood.domain.OrderItem;
import smartfood.domain.OrderStatus;
import smartfood.domain.Payment;
import smartfood.domain.PaymentStatus;
import smartfood.domain.Restaurant;
import smartfood.domain.RestaurantMenuItem;
import smartfood.domain.ScheduledOrder;
import smartfood.domain.StandardOrder;
import smartfood.domain.user;

class OrderWorkflowTest {
    private final Restaurant kitchen = new Restaurant(1, "Kitchen", true);
    private final RestaurantMenuItem meal = new RestaurantMenuItem(
            1, kitchen, new Meal(1, "Lunch", ""), 10, true);
    private final List<OrderItem> items = Collections.singletonList(new OrderItem(meal, 1, 10));
    private final user customer = new user(1, "Sara", "sara@example.org", "test", "CUSTOMER");
    private final Driver driver = new Driver(1, "Ali");
    private final NotificationService notifications = mock(NotificationService.class);
    private final OrderService service = new OrderService(new CashPaymentService(), notifications);

    @Test
    void emptyOrdersRejectedAcrossTypes() {
        List<OrderItem> empty = Collections.emptyList();
        assertThrows(IllegalArgumentException.class, () -> new ExpressOrder(1, empty));
        assertThrows(IllegalArgumentException.class, () -> new StandardOrder(2, empty));
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduledOrder(3, empty, LocalDateTime.now().plusDays(1)));
    }

    @Test
    void directConstructionRejectsMissingOrUnavailableItems() {
        assertThrows(IllegalArgumentException.class,
                () -> new Order(1, Collections.singletonList(new OrderItem(null, 1, 1))));
        assertThrows(IllegalArgumentException.class,
                () -> new Order(1, Collections.singletonList(new OrderItem(meal, 0, 10))));
        meal.setAvailable(false);
        assertThrows(IllegalArgumentException.class, () -> new ExpressOrder(1, items));
    }

    @Test
    void minimumChecksFoodSubtotalEvenForExpressOrders() {
        kitchen.setMinimumOrderValue(12);
        assertThrows(IllegalArgumentException.class, () -> service.placeOrder(1, items));
        assertThrows(IllegalArgumentException.class, () -> new ExpressOrder(1, items));
    }

    @Test
    void zoneCannotBeBypassedByShortcuts() {
        kitchen.setDeliveryZone("Nablus");
        assertThrows(IllegalArgumentException.class, () -> service.placeOrder(1, items));
        assertThrows(IllegalArgumentException.class, () -> new StandardOrder(1, items));
        DeliveryDetails outside = new DeliveryDetails(kitchen, "Street 7", "Jenin");
        assertThrows(IllegalArgumentException.class,
                () -> service.placeExpressOrder(1, items, customer, outside));
        assertThrows(IllegalArgumentException.class,
                () -> service.placeScheduledOrder(1, items, customer, outside, LocalDateTime.now().plusDays(1)));
        verifyNoInteractions(notifications);
    }

    @Test
    void cannotCombineRestaurantsToReachMinimum() {
        Restaurant other = new Restaurant(2, "Other", true);
        RestaurantMenuItem second = new RestaurantMenuItem(2, other, meal.getMeal(), 15, true);
        assertThrows(IllegalArgumentException.class, () -> service.placeOrder(1,
                Arrays.asList(items.get(0), new OrderItem(second, 1, 15))));
    }

    @Test
    void directAssignmentChecksEligibilityAndDistanceCannotChangeAfterwards() {
        Order order = service.placeOrder(1, items);
        order.calculateDeliveryCost(12, km -> km);
        Driver bike = new BicycleDriver(2, "Nour");
        assertThrows(IllegalStateException.class, () -> order.assignDriver(bike));
        assertTrue(bike.isAvailable());
        assertNull(order.getAssignedDriver());
        verifyNoInteractions(notifications);
        order.assignDriver(driver);
        assertThrows(IllegalStateException.class, () -> order.calculateDeliveryCost(20, km -> km));
        assertEquals(12, order.getDeliveryDistanceKm());
    }

    @Test
    void cancelledOrderRejectsDriverThroughEitherPath() {
        Order order = service.placeOrder(1, items);
        order.cancel();
        DriverAssignmentService assignment = new DriverAssignmentService(new FirstAvailableDriverStrategy());
        assertThrows(IllegalStateException.class, () -> order.assignDriver(driver));
        assertThrows(IllegalStateException.class,
                () -> assignment.assignDriver(order, Collections.singletonList(driver)));
        assertTrue(driver.isAvailable());
        verify(notifications, never()).notifyDriverAssignment(driver, order);
    }

    @Test
    void cancellationReleasesDriverAndRetainsNotificationRecipient() {
        Order first = service.placeOrder(1, items);
        first.assignDriver(driver);
        first.cancel();
        assertTrue(driver.isAvailable());
        verify(notifications).notifyDriverOrderStatus(driver, first, OrderStatus.CANCELLED);
        Order second = service.placeOrder(2, items);
        second.assignDriver(driver);
        assertFalse(driver.isAvailable());
    }

    @Test
    void fullDeliveryNotifiesParticipantsWithoutManualRegistration() {
        kitchen.setDeliveryZone("Nablus");
        DeliveryDetails details = new DeliveryDetails(kitchen, "Street 7", "Nablus");
        Order order = service.placeOrder(1, items, customer, details);
        order.assignDriver(driver);
        order.confirm();
        order.startPreparing();
        order.markReady();
        order.markOutForDelivery();
        assertFalse(driver.isAvailable());
        order.markDelivered();
        assertTrue(driver.isAvailable());
        verify(notifications).notifyDriverAssigned(customer, order, driver);
        verify(notifications).notifyRestaurantOrderStatus(kitchen, order, OrderStatus.CONFIRMED);
        verify(notifications).notifyDriverOrderStatus(driver, order, OrderStatus.READY);
        verify(notifications).notifyCustomerDeliveryStatus(customer, order, OrderStatus.OUT_FOR_DELIVERY);
        verify(notifications).notifyCustomerDeliveryStatus(customer, order, OrderStatus.DELIVERED);
    }

    @Test
    void specializedOrdersUseTheSameNotificationFlow() {
        kitchen.setDeliveryZone("Nablus");
        DeliveryDetails details = new DeliveryDetails(kitchen, "Street 7", "Nablus");
        ExpressOrder express = service.placeExpressOrder(1, items, customer, details);
        assertEquals(15, express.getTotal());
        express.assignDriver(driver);
        express.cancel();
        LocalDateTime time = LocalDateTime.now().plusDays(1);
        ScheduledOrder scheduled = service.placeScheduledOrder(2, items, customer, details, time);
        assertEquals(time, scheduled.getScheduledDeliveryTime());
        scheduled.assignDriver(driver);
        verify(notifications).notifyDriverAssigned(customer, express, driver);
        verify(notifications).notifyDriverAssigned(customer, scheduled, driver);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void insufficientCashCanBeRetriedButSuccessCannotBeChargedTwice(boolean direct) {
        Order order = service.placeOrder(1, items);
        CashPaymentService cash = new CashPaymentService();
        assertEquals(PaymentStatus.FAILED, service.payInCash(order, 5).getStatus());
        assertNull(order.getCompletedPayment());
        Payment paid = direct ? cash.processCashPayment(order, 10) : service.payInCash(order, 10);
        assertSame(paid, order.getCompletedPayment());
        assertThrows(IllegalStateException.class, () -> new OrderService().payInCash(order, 10));
        assertThrows(IllegalStateException.class, () -> cash.processCashPayment(order, 10));
    }

    @Test
    void duplicateDoesNotReachInjectedPaymentProvider() {
        PaymentService provider = mock(PaymentService.class);
        OrderService orders = new OrderService(provider, notifications);
        Order order = orders.placeOrder(1, items);
        when(provider.processCashPayment(order, 10)).thenReturn(Payment.completed(1, 10, 10));
        orders.payInCash(order, 10);
        assertThrows(IllegalStateException.class, () -> orders.payInCash(order, 10));
        verify(provider).processCashPayment(order, 10);
    }

    @Test
    void wrongReceiptCannotSettleAnOrder() {
        PaymentService processor = mock(PaymentService.class);
        Order order = service.placeOrder(1, items);
        OrderService orders = new OrderService(processor);
        when(processor.processCashPayment(order, 10))
                .thenReturn(Payment.completed(2, 10, 10), Payment.completed(1, 10, 12));
        assertThrows(IllegalArgumentException.class, () -> orders.payInCash(order, 10));
        assertThrows(IllegalArgumentException.class, () -> orders.payInCash(order, 10));
        assertNull(order.getCompletedPayment());
    }

    @Test
    void paidTotalIsStableAndFulfillmentStillWorks() {
        OrderService orders = new OrderService();
        Order order = orders.placeOrder(1, items);
        Payment receipt = orders.payInCash(order, 10);
        assertThrows(IllegalStateException.class, () -> order.applyPricingStrategy(amount -> 0));
        assertThrows(IllegalStateException.class, () -> order.calculateDeliveryCost(5, km -> km));
        assertEquals(receipt.getAmountDue(), order.getTotal());
        order.confirm();
        order.assignDriver(driver);
        order.startPreparing();
        order.markReady();
        order.markOutForDelivery();
        order.markDelivered();
        assertTrue(driver.isAvailable());
    }
}

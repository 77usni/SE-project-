package smartfood.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import smartfood.domain.DeliveryDetails;
import smartfood.domain.ExpressOrder;
import smartfood.domain.Order;
import smartfood.domain.OrderItem;
import smartfood.domain.Payment;
import smartfood.domain.Restaurant;
import smartfood.domain.ScheduledOrder;
import smartfood.domain.StandardOrder;
import smartfood.domain.user;

/**
 * Creates orders with status notifications and coordinates cash payments.
 * Each order starts pending. Items must be available, come from one restaurant
 * and meet its minimum food subtotal before any delivery or express fees.
 * Provide delivery details whenever the restaurant has a delivery zone.
 *
 * @see DeliveryDetails
 * @see OrderNotificationObserver
 */
public class OrderService {
    /** Processor that issues a receipt for the cash tendered. */
    private final PaymentService paymentService;
    /** Shared observer attached to each order created by this service. */
    private final OrderNotificationObserver observer;

    /**
     * Uses cash payments and local log notifications.
     */
    public OrderService() {
        this(CashPaymentService::createReceipt);
    }

    /**
     * Uses the supplied payment processor and local log notifications.
     *
     * @param paymentService processor for cash payments
     * @throws NullPointerException if the processor is null
     */
    public OrderService(PaymentService paymentService) {
        this(paymentService, new LoggingNotificationService());
    }

    /**
     * Routes payment and notification events to the supplied services.
     *
     * @param paymentService processor for cash payments
     * @param notifications recipient of order and driver events
     * @throws NullPointerException if the payment processor is null
     * @throws IllegalArgumentException if the notification service is null
     */
    public OrderService(PaymentService paymentService, NotificationService notifications) {
        this.paymentService = Objects.requireNonNull(paymentService, "paymentService");
        this.observer = new OrderNotificationObserver(notifications);
    }

    /**
     * Processes cash and records a successful receipt on the order.
     * The default processor returns a failed receipt for insufficient cash,
     * allowing another attempt on the same order.
     *
     * @param order order to settle
     * @param amountReceived finite, nonnegative amount tendered
     * @return the receipt for this attempt
     * @throws IllegalArgumentException if the order is null, the amount is invalid
     *         or the receipt does not match the transaction
     * @throws IllegalStateException if this order is cancelled or already paid
     */
    public Payment payInCash(Order order, double amountReceived) {
        return PaymentService.chargeOnce(order, amountReceived, paymentService);
    }

    /**
     * Registers the notification observer before handing the order to the caller.
     *
     * @param <T> concrete order type
     * @param order newly created order
     * @return the same order with its observer registered
     */
    private <T extends Order> T observe(T order) {
        order.addStatusObserver(observer);
        return order;
    }

    /**
     * Creates a standard order for a restaurant without a configured delivery zone.
     *
     * @param orderId order identifier
     * @param items nonempty list of items with positive quantities
     * @return a pending standard order without a customer
     * @throws IllegalArgumentException if the items fail validation or a zone is configured
     */
    public Order placeOrder(int orderId, List<OrderItem> items) {
        return observe(new StandardOrder(orderId, items));
    }

    /**
     * Checks the destination and creates a standard order without a linked customer.
     *
     * @param orderId order identifier
     * @param items nonempty list of items with positive quantities
     * @param restaurant restaurant providing all the items
     * @param deliveryAddress address with a letter or digit and no control characters
     * @param customerZone delivery zone matched without regard to case
     * @return a pending standard order
     * @throws IllegalArgumentException if the items, restaurant, address or zone are invalid
     */
    public Order placeOrder(int orderId, List<OrderItem> items, Restaurant restaurant,
            String deliveryAddress, String customerZone) {
        DeliveryDetails delivery = new DeliveryDetails(restaurant, deliveryAddress, customerZone);
        return observe(new StandardOrder(orderId, items, null, delivery));
    }

    /**
     * Creates a standard order and enables customer notifications.
     *
     * @param id order identifier
     * @param items nonempty list of items with positive quantities
     * @param customer customer receiving delivery updates
     * @param delivery destination details, optional only for restaurants without a zone
     * @return the pending order linked to the customer
     * @throws NullPointerException if the customer is null
     * @throws IllegalArgumentException if the items or destination are invalid
     */
    public StandardOrder placeOrder(int id, List<OrderItem> items, user customer,
            DeliveryDetails delivery) {
        return observe(new StandardOrder(id, items, Objects.requireNonNull(customer), delivery));
    }

    /**
     * Creates a priority order with the default express fee and enables customer notifications.
     *
     * @param id order identifier
     * @param items nonempty list of items with positive quantities
     * @param customer customer receiving delivery updates
     * @param delivery destination details, optional only for restaurants without a zone
     * @return the pending order linked to the customer
     * @throws NullPointerException if the customer is null
     * @throws IllegalArgumentException if the items or destination are invalid
     */
    public ExpressOrder placeExpressOrder(int id, List<OrderItem> items, user customer,
            DeliveryDetails delivery) {
        return observe(new ExpressOrder(id, items, Objects.requireNonNull(customer), delivery));
    }

    /**
     * Creates a scheduled order for a future delivery and enables customer notifications.
     *
     * @param id order identifier
     * @param items nonempty list of items with positive quantities
     * @param customer customer receiving delivery updates
     * @param delivery destination details, optional only for restaurants without a zone
     * @param time delivery time after the current local time
     * @return the pending order linked to the customer
     * @throws NullPointerException if the customer is null
     * @throws IllegalArgumentException if the items or destination are invalid
     *         or the delivery time is null or not in the future
     */
    public ScheduledOrder placeScheduledOrder(int id, List<OrderItem> items, user customer,
            DeliveryDetails delivery, LocalDateTime time) {
        return observe(new ScheduledOrder(id, items, Objects.requireNonNull(customer), delivery, time));
    }
}

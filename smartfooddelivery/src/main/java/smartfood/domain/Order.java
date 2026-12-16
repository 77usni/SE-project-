package smartfood.domain;

import java.util.ArrayList;
import java.util.List;

import smartfood.service.DeliveryCostStrategy;
import smartfood.service.PaymentService;
import smartfood.service.PricingStrategy;

public class Order {

    private int orderId;
    private List<OrderItem> items;
    private OrderStatus status;
    private double total;
    private double deliveryDistanceKm;
    private double deliveryCost;
    private Driver assignedDriver;
    private user customer;
    private List<OrderStatusObserver> statusObservers;
    private PricingStrategy pricingStrategy;

    private Payment completedPayment;

    public Order(int orderId, List<OrderItem> items) {
        this(orderId, items, null, null);
    }

    protected Order(int orderId, List<OrderItem> items, user customer, DeliveryDetails delivery) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Order cannot be empty");
        }
        this.customer = customer;
        this.orderId = orderId;
        this.items = new ArrayList<>(items);
        this.status = OrderStatus.PENDING;
        this.deliveryDistanceKm = 0;
        this.deliveryCost = 0;
        this.statusObservers = new ArrayList<>();
        this.total = validateItems(delivery);
    }

    private double validateItems(DeliveryDetails delivery) {
        Restaurant source = null;
        for (OrderItem item : items) {
            if (item == null || item.getQuantity() <= 0) {
                throw new IllegalArgumentException("Invalid order item or quantity");
            }
            RestaurantMenuItem menu = item.getMenuItem();
            if (menu == null || !menu.isAvailable() || menu.getRestaurant() == null
                    || !Double.isFinite(item.getUnitPrice()) || item.getUnitPrice() < 0) {
                throw new IllegalArgumentException("Invalid or unavailable menu item");
            }
            if (source != null && source != menu.getRestaurant()) {
                throw new IllegalArgumentException("Items must belong to one restaurant");
            }
            source = menu.getRestaurant();
        }
        double subtotal = calculateFoodTotal();
        if (!Double.isFinite(subtotal) || !Double.isFinite(source.getMinimumOrderValue())
                || subtotal < source.getMinimumOrderValue()) {
            throw new IllegalArgumentException("Invalid subtotal or below minimum order value");
        }
        if (delivery != null) {
            delivery.validateFor(source);
        } else if (source.getDeliveryZone() != null && !source.getDeliveryZone().trim().isEmpty()) {
            throw new IllegalArgumentException("Delivery address and zone are required");
        }
        return subtotal;
    }

    public Order(int orderId, List<OrderItem> items, user customer) {
        this(orderId, items);
        setCustomer(customer);
    }

    public double calculateTotal() {
        return calculateFoodTotal()
                + deliveryCost
                + getTypeSpecificFee();
    }

    private double calculateFoodTotal() {
        double sum = 0;

        for (OrderItem item : items) {
            sum += item.calculateSubtotal();
        }

        return sum;
    }

    protected double getTypeSpecificFee() {
        return 0;
    }

    protected final void refreshTotal() {
        total = calculatePricedAmount(
                calculateTotal(), pricingStrategy);
    }

    public synchronized double calculateDeliveryCost(
            double distanceKm,
            DeliveryCostStrategy strategy) {
        ensurePriceEditable();

        if (Double.isNaN(distanceKm)
                || Double.isInfinite(distanceKm)
                || distanceKm < 0) {
            throw new IllegalArgumentException(
                    "Distance must be a non-negative number");
        }

        if (strategy == null) {
            throw new IllegalArgumentException(
                    "Delivery cost strategy cannot be null");
        }

        if (assignedDriver != null && distanceKm != deliveryDistanceKm) {
            throw new IllegalStateException("Set delivery distance before assigning a driver");
        }
        double calculatedCost = strategy.calculateCost(distanceKm);

        if (Double.isNaN(calculatedCost)
                || Double.isInfinite(calculatedCost)
                || calculatedCost < 0) {
            throw new IllegalArgumentException(
                    "Delivery cost must be a non-negative number");
        }

        double newBaseAmount = calculateFoodTotal()
                + getTypeSpecificFee()
                + calculatedCost;
        double newTotal = calculatePricedAmount(
                newBaseAmount, pricingStrategy);

        deliveryDistanceKm = distanceKm;
        deliveryCost = calculatedCost;
        total = newTotal;

        return deliveryCost;
    }

    public synchronized double applyPricingStrategy(PricingStrategy strategy) {
        ensurePriceEditable();

        if (strategy == null) {
            throw new IllegalArgumentException(
                    "Pricing strategy cannot be null");
        }

        double newTotal = calculatePricedAmount(
                calculateTotal(), strategy);

        pricingStrategy = strategy;
        total = newTotal;

        return total;
    }

    private double calculatePricedAmount(
            double baseAmount,
            PricingStrategy strategy) {
        double result = strategy == null
                ? baseAmount
                : strategy.calculatePrice(baseAmount);

        if (Double.isNaN(result)
                || Double.isInfinite(result)
                || result < 0) {
            throw new IllegalArgumentException(
                    "Final price must be a non-negative number");
        }

        return result;
    }

    public void cancel() {
        if (status != OrderStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending orders can be cancelled");
        }

        changeStatus(OrderStatus.CANCELLED);
    }

    public void confirm() {
        ensureNotDelivered();

        if (status != OrderStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending orders can be confirmed");
        }

        changeStatus(OrderStatus.CONFIRMED);
    }

    public void startPreparing() {
        ensureNotDelivered();

        if (status != OrderStatus.CONFIRMED) {
            throw new IllegalStateException(
                    "Only confirmed orders can start preparing");
        }

        changeStatus(OrderStatus.PREPARING);
    }

    public void markReady() {
        ensureNotDelivered();

        if (status != OrderStatus.PREPARING) {
            throw new IllegalStateException(
                    "Only preparing orders can be marked ready");
        }

        changeStatus(OrderStatus.READY);
    }

    public void markOutForDelivery() {
        ensureNotDelivered();

        if (status != OrderStatus.READY) {
            throw new IllegalStateException(
                    "Only ready orders can go out for delivery");
        }

        changeStatus(OrderStatus.OUT_FOR_DELIVERY);
    }

    public void markDelivered() {
        ensureNotDelivered();

        if (status != OrderStatus.OUT_FOR_DELIVERY) {
            throw new IllegalStateException(
                    "Only orders out for delivery can be delivered");
        }

        changeStatus(OrderStatus.DELIVERED);
    }

    public void assignDriver(Driver driver) {
        ensureNotDelivered();

        if (driver == null) {
            throw new IllegalArgumentException("Driver cannot be null");
        }

        if (assignedDriver != null) {
            throw new IllegalStateException(
                    "A driver is already assigned to this order");
        }

        if (status == OrderStatus.CANCELLED || !driver.canDeliver(this)) {
            throw new IllegalStateException("Order or driver is not eligible for assignment");
        }
        if (!driver.isAvailable()) {
            throw new IllegalStateException("Driver is not available");
        }

        driver.markBusy();
        assignedDriver = driver;

        for (OrderStatusObserver observer
                : new ArrayList<>(statusObservers)) {
            observer.onDriverAssigned(this, driver);
        }
    }

    public void addStatusObserver(OrderStatusObserver observer) {
        if (observer == null) {
            throw new IllegalArgumentException(
                    "Observer cannot be null");
        }

        if (!statusObservers.contains(observer)) {
            statusObservers.add(observer);
        }
    }

    public void removeStatusObserver(OrderStatusObserver observer) {
        statusObservers.remove(observer);
    }

    private void ensurePriceEditable() {
        ensureNotDelivered();
        if (completedPayment != null || status == OrderStatus.CANCELLED) {
            throw new IllegalStateException("Cannot reprice a paid or cancelled order");
        }
    }

    private void ensureNotDelivered() {
        if (status == OrderStatus.DELIVERED) {
            throw new IllegalStateException(
                    "Delivered orders cannot be modified");
        }
    }

    private void changeStatus(OrderStatus newStatus) {
        OrderStatus previousStatus = status;
        status = newStatus;
        if (assignedDriver != null
                && (newStatus == OrderStatus.DELIVERED || newStatus == OrderStatus.CANCELLED)) {
            assignedDriver.markAvailable();
        }

        for (OrderStatusObserver observer
                : new ArrayList<>(statusObservers)) {
            observer.onStatusChanged(
                    this, previousStatus, newStatus);
        }
    }

    /**
     * Serializes cash attempts on this order, including receipt validation.
     * A failed receipt leaves the order eligible for a later attempt.
     *
     * @param amountReceived cash tendered for this order
     * @param processor payment provider for this attempt
     * @return the receipt issued by the provider
     * @throws IllegalStateException if the order is cancelled or already paid
     * @throws IllegalArgumentException if the amount or receipt is invalid
     */
    public synchronized Payment chargeCashOnce(double amountReceived, PaymentService processor) {
        PaymentService.validateCashPayment(this, amountReceived);
        Payment receipt = processor.processCashPayment(this, amountReceived);
        if (receipt == null || receipt.getAmountReceived() != amountReceived) {
            throw new IllegalArgumentException("Receipt does not match the cash received");
        }
        // A direct cash processor may already have recorded this exact receipt.
        if (completedPayment != receipt) {
            recordPayment(receipt);
        }
        return receipt;
    }

    public synchronized Payment getCompletedPayment() {
        return completedPayment;
    }

    public synchronized void recordPayment(Payment receipt) {
        if (status == OrderStatus.CANCELLED) {
            throw new IllegalStateException("Cancelled orders cannot be paid");
        }
        if (receipt == null || receipt.getOrderId() != orderId || receipt.getAmountDue() != total) {
            throw new IllegalArgumentException("Payment does not match the order");
        }
        if (completedPayment != null) {
            throw new IllegalStateException("Order already paid");
        }
        if (receipt.getStatus() == PaymentStatus.COMPLETED) {
            completedPayment = receipt;
        }
    }

    public int getOrderId() {
        return orderId;
    }

    public List<OrderItem> getItems() {
        return new ArrayList<>(items);
    }

    public OrderStatus getStatus() {
        return status;
    }

    public double getTotal() {
        return total;
    }

    public double getDeliveryDistanceKm() {
        return deliveryDistanceKm;
    }

    public double getDeliveryCost() {
        return deliveryCost;
    }

    public Driver getAssignedDriver() {
        return assignedDriver;
    }

    public user getCustomer() {
        return customer;
    }

    public void setCustomer(user customer) {
        ensureNotDelivered();

        if (customer == null) {
            throw new IllegalArgumentException(
                    "Customer cannot be null");
        }

        this.customer = customer;
    }

    public OrderType getOrderType() {
        return OrderType.STANDARD;
    }
}
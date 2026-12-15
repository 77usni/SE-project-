package smartfood.service;

import smartfood.domain.Order;
import smartfood.domain.OrderStatus;
import smartfood.domain.Payment;

public interface PaymentService {

    static void validateCashPayment(Order order, double amountReceived) {
        if (order == null) {
            throw new IllegalArgumentException(
                    "Order cannot be null");
        }

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new IllegalStateException(
                    "Cancelled orders cannot be paid");
        }

        if (Double.isNaN(amountReceived)
                || Double.isInfinite(amountReceived)
                || amountReceived < 0) {
            throw new IllegalArgumentException(
                    "Received amount must be a non-negative number");
        }
    }

    Payment processCashPayment(Order order, double amountReceived);
}
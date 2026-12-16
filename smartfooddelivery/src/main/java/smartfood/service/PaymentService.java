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

        if (order.getCompletedPayment() != null) {
            throw new IllegalStateException("Order already paid");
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

    static Payment chargeOnce(Order order, double amountReceived, PaymentService processor) {
        if (order == null) {
            throw new IllegalArgumentException("Order cannot be null");
        }
        synchronized (order) {
            validateCashPayment(order, amountReceived);
            Payment receipt = processor.processCashPayment(order, amountReceived);
            if (receipt == null || receipt.getAmountReceived() != amountReceived) {
                throw new IllegalArgumentException("Receipt does not match the cash received");
            }
            // A cash processor can also be called directly and may have recorded this receipt.
            if (order.getCompletedPayment() != receipt) {
                order.recordPayment(receipt);
            }
            return receipt;
        }
    }

    Payment processCashPayment(Order order, double amountReceived);
}
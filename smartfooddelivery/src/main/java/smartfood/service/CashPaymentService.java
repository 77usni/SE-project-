package smartfood.service;

import smartfood.domain.Order;
import smartfood.domain.Payment;

public class CashPaymentService implements PaymentService {

    @Override
    public Payment processCashPayment(
            Order order,
            double amountReceived) {
        PaymentService.validateCashPayment(order, amountReceived);

        double amountDue = order.getTotal();

        if (amountReceived < amountDue) {
            return Payment.failed(
                    order.getOrderId(),
                    amountDue,
                    amountReceived);
        }

        return Payment.completed(
                order.getOrderId(),
                amountDue,
                amountReceived);
    }
}
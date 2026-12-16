package smartfood.service;

import smartfood.domain.Order;
import smartfood.domain.Payment;

public class CashPaymentService implements PaymentService {

    @Override
    public Payment processCashPayment(
            Order order,
            double amountReceived) {
        return PaymentService.chargeOnce(order, amountReceived, CashPaymentService::createReceipt);
    }

    static Payment createReceipt(Order order, double amountReceived) {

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
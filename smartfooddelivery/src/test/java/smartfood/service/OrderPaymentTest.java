package smartfood.service;

import smartfood.domain.OrderFixtures;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import smartfood.domain.Order;
import smartfood.domain.Payment;

class OrderPaymentTest {

    private final PaymentService payments = mock(PaymentService.class);
    private final OrderService orders = new OrderService(payments);
    private final Order order = new Order(7,
            Collections.singletonList(OrderFixtures.item(2, 20.0)));

    @Test
    void forwardsActualCashOnceAndReturnsReceipt() {
        Payment receipt = Payment.completed(7, 40.0, 50.0);
        when(payments.processCashPayment(order, 50.0)).thenReturn(receipt);

        assertSame(receipt, orders.payInCash(order, 50.0));

        verify(payments).processCashPayment(order, 50.0);
        verifyNoMoreInteractions(payments);
    }

    @Test
    void returnsFailedPaymentWithoutRetrying() {
        Payment failure = Payment.failed(7, 40.0, 30.0);
        when(payments.processCashPayment(order, 30.0)).thenReturn(failure);

        assertSame(failure, orders.payInCash(order, 30.0));

        verify(payments).processCashPayment(order, 30.0);
        verifyNoMoreInteractions(payments);
    }

    @Test
    void cancelledOrderNeverReachesPaymentService() {
        order.cancel();
        assertThrows(IllegalStateException.class, () -> orders.payInCash(order, 40.0));
        verifyNoInteractions(payments);
    }

    @Test
    void invalidAmountNeverReachesPaymentService() {
        assertThrows(IllegalArgumentException.class,
                () -> orders.payInCash(order, Double.POSITIVE_INFINITY));
        verifyNoInteractions(payments);
    }

    @Test
    void defaultServiceCalculatesChange() {
        Payment receipt = new OrderService().payInCash(order, 50.0);
        assertEquals(10.0, receipt.getChangeDue(), 0.001);
    }

    @Test
    void simultaneousAttemptsAcrossServicesChargeTheProviderOnlyOnce() throws Exception {
        Payment receipt = Payment.completed(7, 40.0, 50.0);
        when(payments.processCashPayment(order, 50.0)).thenReturn(receipt);
        OrderService other = new OrderService(payments);
        CyclicBarrier start = new CyclicBarrier(2);
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> first = workers.submit(() -> attemptPayment(orders, start));
            Future<Integer> second = workers.submit(() -> attemptPayment(other, start));
            assertEquals(1, first.get(10, TimeUnit.SECONDS) + second.get(10, TimeUnit.SECONDS));
            assertSame(receipt, order.getCompletedPayment());
            verify(payments).processCashPayment(order, 50.0);
        } finally {
            workers.shutdownNow();
        }
    }

    private int attemptPayment(OrderService service, CyclicBarrier start) throws Exception {
        start.await(5, TimeUnit.SECONDS);
        try {
            Payment result = service.payInCash(order, 50.0);
            assertSame(result, order.getCompletedPayment());
            return 1;
        } catch (IllegalStateException duplicate) {
            assertEquals("Order already paid", duplicate.getMessage());
            return 0;
        }
    }
}

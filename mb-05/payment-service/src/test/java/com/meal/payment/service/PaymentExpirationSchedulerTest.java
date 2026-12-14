
package com.meal.payment.service;

import com.meal.contract.constant.PaymentStatus;
import com.meal.payment.entity.Payment;
import com.meal.payment.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentExpirationSchedulerTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentService paymentService;

    @InjectMocks
    private PaymentExpirationScheduler paymentExpirationScheduler;

    private Payment payment1;
    private Payment payment2;

    @BeforeEach
    void setUp() {
        payment1 = Payment.builder()
                .orderId("ORDER001")
                .orderCode(100001L)
                .status(PaymentStatus.PENDING)
                .expiredAt(LocalDateTime.now().minusMinutes(5))
                .build();

        payment2 = Payment.builder()
                .orderId("ORDER002")
                .orderCode(100002L)
                .status(PaymentStatus.PENDING)
                .expiredAt(LocalDateTime.now().minusMinutes(10))
                .build();
    }

    // 1. Có thanh toán hết hạn -> gọi expireIfNeeded
    @Test
    void expirePendingPayments_ShouldExpirePayments_WhenPaymentsAreFound() {

        when(paymentRepository
                .findTop100ByStatusAndExpiredAtBeforeOrderByExpiredAtAsc(
                        eq(PaymentStatus.PENDING),
                        any(LocalDateTime.class)))
                .thenReturn(List.of(payment1, payment2));

        paymentExpirationScheduler.expirePendingPayments();

        verify(paymentRepository).findTop100ByStatusAndExpiredAtBeforeOrderByExpiredAtAsc(
                eq(PaymentStatus.PENDING),
                any(LocalDateTime.class)
        );

        verify(paymentService).expireIfNeeded(100001L);
        verify(paymentService).expireIfNeeded(100002L);

        verifyNoMoreInteractions(paymentService);
    }

    // 2. Không có thanh toán hết hạn -> không gọi expireIfNeeded
    @Test
    void expirePendingPayments_ShouldDoNothing_WhenNoExpiredPaymentsFound() {

        when(paymentRepository
                .findTop100ByStatusAndExpiredAtBeforeOrderByExpiredAtAsc(
                        eq(PaymentStatus.PENDING),
                        any(LocalDateTime.class)))
                .thenReturn(List.of());

        paymentExpirationScheduler.expirePendingPayments();

        verify(paymentRepository).findTop100ByStatusAndExpiredAtBeforeOrderByExpiredAtAsc(
                eq(PaymentStatus.PENDING),
                any(LocalDateTime.class)
        );

        verifyNoInteractions(paymentService);
    }

    // 3. Một thanh toán xử lý lỗi -> vẫn tiếp tục xử lý thanh toán tiếp theo
    @Test
    void expirePendingPayments_ShouldContinue_WhenOnePaymentFails() {

        when(paymentRepository
                .findTop100ByStatusAndExpiredAtBeforeOrderByExpiredAtAsc(
                        eq(PaymentStatus.PENDING),
                        any(LocalDateTime.class)))
                .thenReturn(List.of(payment1, payment2));

        doThrow(new RuntimeException("Payment expiration failed"))
                .when(paymentService)
                .expireIfNeeded(100001L);

        assertDoesNotThrow(
                () -> paymentExpirationScheduler.expirePendingPayments()
        );

        verify(paymentService).expireIfNeeded(100001L);
        verify(paymentService).expireIfNeeded(100002L);
    }

    // 4. Repository gặp lỗi -> kiểm tra exception được truyền ra
    @Test
    void expirePendingPayments_ShouldThrowException_WhenRepositoryFails() {

        when(paymentRepository
                .findTop100ByStatusAndExpiredAtBeforeOrderByExpiredAtAsc(
                        eq(PaymentStatus.PENDING),
                        any(LocalDateTime.class)))
                .thenThrow(new RuntimeException("Database error"));

        org.junit.jupiter.api.Assertions.assertThrows(
                RuntimeException.class,
                () -> paymentExpirationScheduler.expirePendingPayments()
        );

        verifyNoInteractions(paymentService);
    }
}

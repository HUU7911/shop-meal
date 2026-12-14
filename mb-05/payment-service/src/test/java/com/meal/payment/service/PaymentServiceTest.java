
package com.meal.payment.service;

import com.meal.contract.constant.PaymentStatus;
import com.meal.contract.event.PaymentPaidEvent;
import com.meal.payment.dto.request.CreatePaymentRequest;
import com.meal.payment.dto.response.PaymentResponse;
import com.meal.payment.entity.Payment;
import com.meal.payment.exception.AppException;
import com.meal.payment.repository.PaymentRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import vn.payos.PayOS;
import vn.payos.model.v2.paymentRequests.CreatePaymentLinkRequest;
import vn.payos.model.v2.paymentRequests.CreatePaymentLinkResponse;
import vn.payos.model.v2.paymentRequests.PaymentLinkStatus;
import vn.payos.model.webhooks.Webhook;
import vn.payos.model.webhooks.WebhookData;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock(answer = org.mockito.Answers.RETURNS_DEEP_STUBS)
    private PayOS payOS;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private org.springframework.context.ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private PaymentService paymentService;

    private static final String ORDER_ID = "1001";
    private static final Long ORDER_CODE = 123456789L;
    private static final BigDecimal AMOUNT = new BigDecimal("100000");

    private CreatePaymentRequest request;
    private Payment payment;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                paymentService, "cancelUrl", "http://localhost:3000/cancel"
        );

        ReflectionTestUtils.setField(
                paymentService, "returnUrl", "http://localhost:3000/success"
        );

        ReflectionTestUtils.setField(
                paymentService, "expireMinutes", 15L
        );

        request = new CreatePaymentRequest(ORDER_ID, AMOUNT);

        payment = Payment.builder()
                .orderId(ORDER_ID)
                .orderCode(ORDER_CODE)
                .amount(AMOUNT)
                .status(PaymentStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .expiredAt(LocalDateTime.now().plusMinutes(10))
                .paymentLinkId("payment-link-123")
                .checkoutUrl("https://payos.vn/checkout")
                .build();
    }

    // =========================================================
    // CREATE PAYMENT TESTS
    // =========================================================

    @Test
    void createPayment_returnsExistingPayment_whenPaymentAlreadyPaid() {
        payment.setStatus(PaymentStatus.PAID);

        when(paymentRepository.findByOrderIdForUpdate(ORDER_ID))
                .thenReturn(Optional.of(payment));

        PaymentResponse response = paymentService.createPayment(request);

        assertNotNull(response);
        assertEquals(ORDER_ID, response.orderId());
        assertEquals(ORDER_CODE, response.orderCode());
        assertEquals("PAID", response.status());

        verify(paymentRepository).findByOrderIdForUpdate(ORDER_ID);
        verifyNoInteractions(payOS);
    }

    @Test
    void createPayment_reusesExistingPayment_whenPendingAndNotExpired() {
        when(paymentRepository.findByOrderIdForUpdate(ORDER_ID))
                .thenReturn(Optional.of(payment));

        PaymentResponse response = paymentService.createPayment(request);

        assertNotNull(response);
        assertEquals(ORDER_ID, response.orderId());
        assertEquals(ORDER_CODE, response.orderCode());
        assertEquals("PENDING", response.status());
        assertEquals("https://payos.vn/checkout", response.checkoutUrl());

        verifyNoInteractions(payOS);
        verify(paymentRepository, never()).saveAndFlush(any(Payment.class));
    }

    @Test
    void createPayment_createsNewPayment_whenNoPreviousPayment() {
        when(paymentRepository.findByOrderIdForUpdate(ORDER_ID))
                .thenReturn(Optional.empty());

        CreatePaymentLinkResponse link =
                mock(CreatePaymentLinkResponse.class);

        when(payOS.paymentRequests().create(any(CreatePaymentLinkRequest.class)))
                .thenReturn(link);

        when(link.getPaymentLinkId()).thenReturn("new-payment-link");
        when(link.getCheckoutUrl()).thenReturn("https://payos.vn/new-checkout");

        when(paymentRepository.saveAndFlush(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse response = paymentService.createPayment(request);

        assertNotNull(response);
        assertEquals(ORDER_ID, response.orderId());
        assertEquals(AMOUNT, response.amount());
        assertEquals("PENDING", response.status());
        assertEquals("https://payos.vn/new-checkout", response.checkoutUrl());
        assertNotNull(response.orderCode());
        assertNotNull(response.expiredAt());

        ArgumentCaptor<Payment> captor =
                ArgumentCaptor.forClass(Payment.class);

        verify(paymentRepository).saveAndFlush(captor.capture());

        Payment saved = captor.getValue();

        assertEquals(ORDER_ID, saved.getOrderId());
        assertEquals(AMOUNT, saved.getAmount());
        assertEquals(PaymentStatus.PENDING, saved.getStatus());
        assertEquals("new-payment-link", saved.getPaymentLinkId());
        assertNotNull(saved.getOrderCode());
        assertNotNull(saved.getExpiredAt());
    }

    @Test
    void createPayment_createsNewLink_whenPreviousPaymentExpired() {
        payment.setExpiredAt(LocalDateTime.now().minusMinutes(5));

        when(paymentRepository.findByOrderIdForUpdate(ORDER_ID))
                .thenReturn(Optional.of(payment));

        CreatePaymentLinkResponse link =
                mock(CreatePaymentLinkResponse.class);

        when(payOS.paymentRequests().create(any(CreatePaymentLinkRequest.class)))
                .thenReturn(link);

        when(link.getPaymentLinkId()).thenReturn("replacement-link");
        when(link.getCheckoutUrl()).thenReturn("https://payos.vn/replacement");

        when(paymentRepository.saveAndFlush(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse response = paymentService.createPayment(request);

        assertEquals("PENDING", response.status());
        assertEquals("https://payos.vn/replacement", response.checkoutUrl());

        verify(payOS.paymentRequests())
                .create(any(CreatePaymentLinkRequest.class));

        verify(paymentRepository).saveAndFlush(payment);
    }

    @Test
    void createPayment_throwsAppException_whenPayOSCreateFails() {
        when(paymentRepository.findByOrderIdForUpdate(ORDER_ID))
                .thenReturn(Optional.empty());

        when(payOS.paymentRequests().create(any(CreatePaymentLinkRequest.class)))
                .thenThrow(new RuntimeException("PayOS error"));

        assertThrows(
                AppException.class,
                () -> paymentService.createPayment(request)
        );

        verify(paymentRepository, never()).saveAndFlush(any(Payment.class));
    }

    @Test
    void createPayment_cancelsRemoteLinkAndThrows_whenDatabaseSaveFails() {
        when(paymentRepository.findByOrderIdForUpdate(ORDER_ID))
                .thenReturn(Optional.empty());

        CreatePaymentLinkResponse link =
                mock(CreatePaymentLinkResponse.class);

        when(payOS.paymentRequests().create(any(CreatePaymentLinkRequest.class)))
                .thenReturn(link);

        when(link.getPaymentLinkId()).thenReturn("link-123");
        when(link.getCheckoutUrl()).thenReturn("https://payos.vn/checkout");

        when(paymentRepository.saveAndFlush(any(Payment.class)))
                .thenThrow(new RuntimeException("Database error"));

        assertThrows(
                AppException.class,
                () -> paymentService.createPayment(request)
        );

        verify(payOS.paymentRequests()).cancel(anyLong(), anyString());
    }

    @Test
    void createPayment_throwsAppException_whenUniqueConstraintIsViolated() {
        when(paymentRepository.findByOrderIdForUpdate(ORDER_ID))
                .thenReturn(Optional.empty());

        CreatePaymentLinkResponse link =
                mock(CreatePaymentLinkResponse.class);

        when(payOS.paymentRequests().create(any(CreatePaymentLinkRequest.class)))
                .thenReturn(link);

        when(link.getPaymentLinkId()).thenReturn("link-123");
        when(link.getCheckoutUrl()).thenReturn("https://payos.vn/checkout");

        when(paymentRepository.saveAndFlush(any(Payment.class)))
                .thenThrow(
                        new DataIntegrityViolationException("duplicate order")
                );

        assertThrows(
                AppException.class,
                () -> paymentService.createPayment(request)
        );

        verify(payOS.paymentRequests()).cancel(anyLong(), anyString());
    }

    // =========================================================
    // WEBHOOK TESTS
    // =========================================================

    @Test
    void handleWebhook_throwsAppException_whenSignatureIsInvalid() {
        Webhook webhook = mock(Webhook.class);

        when(payOS.webhooks().verify(webhook))
                .thenThrow(new RuntimeException("Invalid signature"));

        assertThrows(
                AppException.class,
                () -> paymentService.handleWebhook(webhook)
        );

        verify(paymentRepository, never())
                .findByOrderCodeForUpdate(anyLong());
    }

    @Test
    void handleWebhook_ignoresUnknownOrderCode() {
        Webhook webhook = mock(Webhook.class);
        WebhookData data = mock(WebhookData.class);

        when(payOS.webhooks().verify(webhook)).thenReturn(data);
        when(data.getOrderCode()).thenReturn(ORDER_CODE);

        when(paymentRepository.findByOrderCodeForUpdate(ORDER_CODE))
                .thenReturn(Optional.empty());

        assertDoesNotThrow(
                () -> paymentService.handleWebhook(webhook)
        );

        verify(paymentRepository, never()).save(any(Payment.class));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void handleWebhook_marksPaymentPaid_whenWebhookIsValid() {
        Webhook webhook = mock(Webhook.class);
        WebhookData data = mock(WebhookData.class);

        when(payOS.webhooks().verify(webhook)).thenReturn(data);

        when(data.getOrderCode()).thenReturn(ORDER_CODE);
        when(data.getAmount()).thenReturn(100000L);
        when(data.getCode()).thenReturn("00");
        when(data.getReference()).thenReturn("TXN123");

        when(paymentRepository.findByOrderCodeForUpdate(ORDER_CODE))
                .thenReturn(Optional.of(payment));

        paymentService.handleWebhook(webhook);

        assertEquals(PaymentStatus.PAID, payment.getStatus());
        assertNotNull(payment.getPaidAt());
        assertEquals("TXN123", payment.getTransactionReference());

        verify(paymentRepository).save(payment);

        verify(eventPublisher)
                .publishEvent(any(PaymentPaidEvent.class));
    }

    @Test
    void handleWebhook_ignoresWebhook_whenAmountDoesNotMatch() {
        Webhook webhook = mock(Webhook.class);
        WebhookData data = mock(WebhookData.class);

        when(payOS.webhooks().verify(webhook)).thenReturn(data);

        when(data.getOrderCode()).thenReturn(ORDER_CODE);
        when(data.getAmount()).thenReturn(50000L);

        when(paymentRepository.findByOrderCodeForUpdate(ORDER_CODE))
                .thenReturn(Optional.of(payment));

        paymentService.handleWebhook(webhook);

        assertEquals(PaymentStatus.PENDING, payment.getStatus());

        verify(paymentRepository, never()).save(any(Payment.class));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void handleWebhook_ignoresWebhook_whenPayOSCodeIsNotSuccess() {
        Webhook webhook = mock(Webhook.class);
        WebhookData data = mock(WebhookData.class);

        when(payOS.webhooks().verify(webhook)).thenReturn(data);

        when(data.getOrderCode()).thenReturn(ORDER_CODE);
        when(data.getAmount()).thenReturn(100000L);
        when(data.getCode()).thenReturn("01");

        when(paymentRepository.findByOrderCodeForUpdate(ORDER_CODE))
                .thenReturn(Optional.of(payment));

        paymentService.handleWebhook(webhook);

        assertEquals(PaymentStatus.PENDING, payment.getStatus());

        verify(paymentRepository, never()).save(any(Payment.class));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void handleWebhook_doesNotProcessAgain_whenPaymentAlreadyPaid() {
        payment.setStatus(PaymentStatus.PAID);

        Webhook webhook = mock(Webhook.class);
        WebhookData data = mock(WebhookData.class);

        when(payOS.webhooks().verify(webhook)).thenReturn(data);
        when(data.getOrderCode()).thenReturn(ORDER_CODE);

        when(paymentRepository.findByOrderCodeForUpdate(ORDER_CODE))
                .thenReturn(Optional.of(payment));

        paymentService.handleWebhook(webhook);

        verify(paymentRepository, never()).save(any(Payment.class));
        verify(eventPublisher, never()).publishEvent(any());
    }

    // =========================================================
    // EXPIRE PAYMENT TESTS
    // =========================================================

    @Test
    void expireIfNeeded_doesNothing_whenPaymentDoesNotExist() {
        when(paymentRepository.findByOrderCodeForUpdate(ORDER_CODE))
                .thenReturn(Optional.empty());

        assertDoesNotThrow(
                () -> paymentService.expireIfNeeded(ORDER_CODE)
        );

        verifyNoInteractions(payOS);
    }

    @Test
    void expireIfNeeded_doesNothing_whenPaymentIsAlreadyPaid() {
        payment.setStatus(PaymentStatus.PAID);

        when(paymentRepository.findByOrderCodeForUpdate(ORDER_CODE))
                .thenReturn(Optional.of(payment));

        paymentService.expireIfNeeded(ORDER_CODE);

        verifyNoInteractions(payOS);
    }

    @Test
    void expireIfNeeded_doesNothing_whenPaymentHasNotExpired() {
        payment.setExpiredAt(LocalDateTime.now().plusMinutes(10));

        when(paymentRepository.findByOrderCodeForUpdate(ORDER_CODE))
                .thenReturn(Optional.of(payment));

        paymentService.expireIfNeeded(ORDER_CODE);

        verifyNoInteractions(payOS);
    }

    @Test
    void expireIfNeeded_cancelsPayment_whenRemoteStatusIsPending() {
        payment.setExpiredAt(LocalDateTime.now().minusMinutes(5));

        when(paymentRepository.findByOrderCodeForUpdate(ORDER_CODE))
                .thenReturn(Optional.of(payment));

        when(payOS.paymentRequests().get(ORDER_CODE).getStatus())
                .thenReturn(PaymentLinkStatus.PENDING);

        paymentService.expireIfNeeded(ORDER_CODE);

        assertEquals(PaymentStatus.CANCELLED, payment.getStatus());

        verify(payOS.paymentRequests())
                .cancel(eq(ORDER_CODE), anyString());

        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void expireIfNeeded_marksPaid_whenRemoteStatusIsPaid() {
        payment.setExpiredAt(LocalDateTime.now().minusMinutes(5));

        when(paymentRepository.findByOrderCodeForUpdate(ORDER_CODE))
                .thenReturn(Optional.of(payment));

        when(payOS.paymentRequests().get(ORDER_CODE).getStatus())
                .thenReturn(PaymentLinkStatus.PAID);

        paymentService.expireIfNeeded(ORDER_CODE);

        assertEquals(PaymentStatus.PAID, payment.getStatus());
        assertNotNull(payment.getPaidAt());

        verify(paymentRepository).save(payment);

        verify(eventPublisher)
                .publishEvent(any(PaymentPaidEvent.class));
    }

    @Test
    void expireIfNeeded_marksCancelled_whenRemoteStatusIsCancelled() {
        payment.setExpiredAt(LocalDateTime.now().minusMinutes(5));

        when(paymentRepository.findByOrderCodeForUpdate(ORDER_CODE))
                .thenReturn(Optional.of(payment));

        when(payOS.paymentRequests().get(ORDER_CODE).getStatus())
                .thenReturn(PaymentLinkStatus.CANCELLED);

        paymentService.expireIfNeeded(ORDER_CODE);

        assertEquals(PaymentStatus.CANCELLED, payment.getStatus());

        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void expireIfNeeded_marksCancelled_whenRemoteStatusIsExpired() {
        payment.setExpiredAt(LocalDateTime.now().minusMinutes(5));

        when(paymentRepository.findByOrderCodeForUpdate(ORDER_CODE))
                .thenReturn(Optional.of(payment));

        when(payOS.paymentRequests().get(ORDER_CODE).getStatus())
                .thenReturn(PaymentLinkStatus.EXPIRED);

        paymentService.expireIfNeeded(ORDER_CODE);

        assertEquals(PaymentStatus.CANCELLED, payment.getStatus());

        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void expireIfNeeded_marksFailed_whenRemoteStatusIsFailed() {
        payment.setExpiredAt(LocalDateTime.now().minusMinutes(5));

        when(paymentRepository.findByOrderCodeForUpdate(ORDER_CODE))
                .thenReturn(Optional.of(payment));

        when(payOS.paymentRequests().get(ORDER_CODE).getStatus())
                .thenReturn(PaymentLinkStatus.FAILED);

        paymentService.expireIfNeeded(ORDER_CODE);

        assertEquals(PaymentStatus.FAILED, payment.getStatus());

        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void expireIfNeeded_throwsAppException_whenPayOSCannotBeReached() {
        payment.setExpiredAt(LocalDateTime.now().minusMinutes(5));

        when(paymentRepository.findByOrderCodeForUpdate(ORDER_CODE))
                .thenReturn(Optional.of(payment));

        when(payOS.paymentRequests().get(ORDER_CODE))
                .thenThrow(new RuntimeException("PayOS unavailable"));

        assertThrows(
                AppException.class,
                () -> paymentService.expireIfNeeded(ORDER_CODE)
        );

        assertEquals(PaymentStatus.PENDING, payment.getStatus());

        verify(eventPublisher, never()).publishEvent(any());
    }
}

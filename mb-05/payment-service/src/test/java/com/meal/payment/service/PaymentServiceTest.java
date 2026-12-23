package com.meal.payment.service;

import com.meal.contract.constant.PaymentStatus;
import com.meal.payment.entity.OutboxEvent;
import com.meal.payment.entity.Payment;
import com.meal.payment.exception.AppException;
import com.meal.payment.exception.ErrorCode;
import com.meal.payment.repository.OutboxRepository;
import com.meal.payment.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;
import vn.payos.PayOS;
import vn.payos.model.v2.paymentRequests.PaymentLinkStatus;
import vn.payos.model.webhooks.Webhook;
import vn.payos.model.webhooks.WebhookData;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    private static final Long CODE = 123L;
    private static final String ORDER_ID = "order-1";

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    PayOS payOS;
    @Mock
    PaymentRepository paymentRepository;
    @Mock
    OutboxRepository outboxRepository;

    PaymentService service;
    Webhook webhook;
    Payment payment;

    @BeforeEach
    void setUp() {
        service = new PaymentService(payOS, paymentRepository, outboxRepository,
                JsonMapper.builder().build());
        webhook = mock(Webhook.class);
        payment = Payment.builder()
                .orderId(ORDER_ID)
                .orderCode(CODE)
                .amount(new BigDecimal("100000.00"))
                .status(PaymentStatus.PENDING)
                .build();
    }

    // ---------- handleWebhook ----------

    @Test
    void webhook_validPayment_marksPaidAndWritesOutbox() throws Exception {
        givenWebhook("00", 100000L);
        givenPaymentByCode();

        service.handleWebhook(webhook);

        assertEquals(PaymentStatus.PAID, payment.getStatus());
        assertNotNull(payment.getPaidAt());
        assertEquals("REF-1", payment.getTransactionReference());

        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepository).save(captor.capture());
        assertEquals("payment-paid", captor.getValue().getTopic());
        assertEquals(ORDER_ID, captor.getValue().getMessageKey());
        assertTrue(captor.getValue().getPayload().contains(ORDER_ID));
    }

    @Test
    void webhook_invalidSignature_throws() throws Exception {
        when(payOS.webhooks().verify(webhook)).thenThrow(new RuntimeException("bad signature"));

        AppException ex = assertThrows(AppException.class, () -> service.handleWebhook(webhook));

        assertEquals(ErrorCode.INVALID_WEBHOOK_SIGNATURE, ex.getErrorCode());
        verifyNoInteractions(paymentRepository, outboxRepository);
    }

    @Test
    void webhook_unknownOrderCode_isIgnored() throws Exception {
        givenWebhook("00", 100000L);
        when(paymentRepository.findByOrderCodeForUpdate(CODE)).thenReturn(Optional.empty());

        service.handleWebhook(webhook);

        verifyNoInteractions(outboxRepository);
    }

    @Test
    void webhook_alreadyPaid_doesNotPublishAgain() throws Exception {
        payment.setStatus(PaymentStatus.PAID);
        givenWebhook("00", 100000L);
        givenPaymentByCode();

        service.handleWebhook(webhook);

        verifyNoInteractions(outboxRepository);
    }

    @Test
    void webhook_failedCode_doesNotRecordMismatch() throws Exception {
        givenWebhook("01", 50000L);
        givenPaymentByCode();

        service.handleWebhook(webhook);

        assertEquals(PaymentStatus.PENDING, payment.getStatus());
        assertNull(payment.getMismatchAmount());
        verifyNoInteractions(outboxRepository);
    }

    @Test
    void webhook_amountMismatch_recordsItAndStaysPending() throws Exception {
        givenWebhook("00", 50000L);
        givenPaymentByCode();

        service.handleWebhook(webhook);

        assertEquals(PaymentStatus.PENDING, payment.getStatus());
        assertEquals(0, new BigDecimal("50000").compareTo(payment.getMismatchAmount()));
        assertEquals("REF-1", payment.getMismatchReference());
        verifyNoInteractions(outboxRepository);
    }

    @Test
    void webhook_moneyArrivesAfterCancel_stillMarksPaid() throws Exception {
        payment.setStatus(PaymentStatus.CANCELLED);
        givenWebhook("00", 100000L);
        givenPaymentByCode();

        service.handleWebhook(webhook);

        assertEquals(PaymentStatus.PAID, payment.getStatus());
        verify(outboxRepository).save(any(OutboxEvent.class));
    }

    // ---------- expireIfNeeded ----------

    @Test
    void expire_remoteAlreadyPaid_writesOutbox() throws Exception {
        payment.setExpiredAt(LocalDateTime.now().minusMinutes(10));
        givenPaymentByCode();
        when(payOS.paymentRequests().get(CODE).getStatus()).thenReturn(PaymentLinkStatus.PAID);

        service.expireIfNeeded(CODE);

        assertEquals(PaymentStatus.PAID, payment.getStatus());
        verify(outboxRepository).save(any(OutboxEvent.class));
    }

    // ---------- cancelByOrderId ----------

    @Test
    void cancel_pendingPayment_cancelsAtPayOS() throws Exception {
        when(paymentRepository.findByOrderIdForUpdate(ORDER_ID)).thenReturn(Optional.of(payment));

        service.cancelByOrderId(ORDER_ID);

        verify(payOS.paymentRequests()).cancel(CODE, "Order cancelled");
        assertEquals(PaymentStatus.CANCELLED, payment.getStatus());
    }

    @Test
    void cancel_paidPayment_isLeftAlone() throws Exception {
        payment.setStatus(PaymentStatus.PAID);
        when(paymentRepository.findByOrderIdForUpdate(ORDER_ID)).thenReturn(Optional.of(payment));

        service.cancelByOrderId(ORDER_ID);

        assertEquals(PaymentStatus.PAID, payment.getStatus());
        verifyNoInteractions(payOS);
    }

    @Test
    void cancel_noPayment_doesNothing() {
        when(paymentRepository.findByOrderIdForUpdate(ORDER_ID)).thenReturn(Optional.empty());

        service.cancelByOrderId(ORDER_ID);

        verifyNoInteractions(payOS);
    }

    @Test
    void cancel_payOSFails_throwsSoKafkaRetries() throws Exception {
        when(paymentRepository.findByOrderIdForUpdate(ORDER_ID)).thenReturn(Optional.of(payment));
        when(payOS.paymentRequests().cancel(CODE, "Order cancelled"))
                .thenThrow(new RuntimeException("PayOS down"));

        assertThrows(RuntimeException.class, () -> service.cancelByOrderId(ORDER_ID));
        assertEquals(PaymentStatus.PENDING, payment.getStatus());
        verify(outboxRepository, never()).save(any());
    }

    // ---------- helpers ----------

    private void givenWebhook(String code, long amount) throws Exception {
        WebhookData data = mock(WebhookData.class);
        lenient().when(data.getOrderCode()).thenReturn(CODE);
        lenient().when(data.getAmount()).thenReturn(amount);
        lenient().when(data.getCode()).thenReturn(code);
        lenient().when(data.getReference()).thenReturn("REF-1");
        when(payOS.webhooks().verify(webhook)).thenReturn(data);
    }

    private void givenPaymentByCode() {
        when(paymentRepository.findByOrderCodeForUpdate(CODE)).thenReturn(Optional.of(payment));
    }
}

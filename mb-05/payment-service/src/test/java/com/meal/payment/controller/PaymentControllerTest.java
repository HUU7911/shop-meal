
package com.meal.payment.controller;

import com.meal.payment.dto.request.CreatePaymentRequest;
import com.meal.payment.dto.response.PaymentResponse;
import com.meal.payment.service.PaymentService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import vn.payos.model.webhooks.Webhook;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class PaymentControllerTest {

    @Mock
    private PaymentService paymentService;

    private PaymentController paymentController;

    private MockMvc mockMvc;

    private static final String ORDER_ID = "ORDER-1001";

    private static final BigDecimal AMOUNT =
            new BigDecimal("100000");

    private PaymentResponse paymentResponse;

    @BeforeEach
    void setUp() {

        paymentController = new PaymentController(paymentService);

        mockMvc = MockMvcBuilders
                .standaloneSetup(paymentController)
                .setControllerAdvice(
                        new com.meal.payment.exception.GlobalExceptionHandler()
                )
                .build();

        paymentResponse = PaymentResponse.builder()
                .paymentId("payment-link-123")
                .orderId(ORDER_ID)
                .orderCode(123456789L)
                .amount(AMOUNT)
                .checkoutUrl("https://payos.vn/checkout")
                .status("PENDING")
                .expiredAt(LocalDateTime.now().plusMinutes(15))
                .build();
    }

    // =====================================================
    // 1. CREATE PAYMENT API TEST
    // =====================================================

    @Test
    void createPayment_shouldReturn200_whenRequestIsValid()
            throws Exception {

        when(paymentService.createPayment(any(CreatePaymentRequest.class)))
                .thenReturn(paymentResponse);

        mockMvc.perform(post("/paid/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "orderId": "ORDER-1001",
                                    "amount": 100000
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.orderId")
                        .value(ORDER_ID))
                .andExpect(jsonPath("$.results.orderCode")
                        .value(123456789))
                .andExpect(jsonPath("$.results.amount")
                        .value(100000))
                .andExpect(jsonPath("$.results.status")
                        .value("PENDING"))
                .andExpect(jsonPath("$.results.checkoutUrl")
                        .value("https://payos.vn/checkout"));

        verify(paymentService, times(1))
                .createPayment(any(CreatePaymentRequest.class));
    }

    @Test
    void createPayment_shouldReturn400_whenOrderIdIsBlank()
            throws Exception {

        mockMvc.perform(post("/paid/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "orderId": "",
                                    "amount": 100000
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(paymentService, never())
                .createPayment(any(CreatePaymentRequest.class));
    }

    @Test
    void createPayment_shouldReturn400_whenOrderIdIsMissing()
            throws Exception {

        mockMvc.perform(post("/paid/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "amount": 100000
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(paymentService, never())
                .createPayment(any(CreatePaymentRequest.class));
    }

    @Test
    void createPayment_shouldReturn400_whenAmountIsBelowMinimum()
            throws Exception {

        mockMvc.perform(post("/paid/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "orderId": "ORDER-1001",
                                    "amount": 500
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(paymentService, never())
                .createPayment(any(CreatePaymentRequest.class));
    }

    @Test
    void createPayment_shouldReturn400_whenAmountIsNull()
            throws Exception {

        mockMvc.perform(post("/paid/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "orderId": "ORDER-1001",
                                    "amount": null
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(paymentService, never())
                .createPayment(any(CreatePaymentRequest.class));
    }

    @Test
    void createPayment_shouldReturn400_whenRequestBodyIsInvalid()
            throws Exception {

        mockMvc.perform(post("/paid/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "orderId": "ORDER-1001",
                                    "amount": "abc"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(paymentService, never())
                .createPayment(any(CreatePaymentRequest.class));
    }

    @Test
    void createPayment_shouldReturn400_whenServiceThrowsException()
            throws Exception {

        when(paymentService.createPayment(any(CreatePaymentRequest.class)))
                .thenThrow(new RuntimeException("Payment service error"));

        mockMvc.perform(post("/paid/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "orderId": "ORDER-1001",
                                    "amount": 100000
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(paymentService, times(1))
                .createPayment(any(CreatePaymentRequest.class));
    }

    // =====================================================
    // 2. PAYOS WEBHOOK API TEST
    // =====================================================

    @Test
    void handleWebhook_shouldProcessWebhookSuccessfully() {

        Webhook webhook = mock(Webhook.class);

        assertDoesNotThrow(
                () -> paymentController.handleWebhook(webhook)
        );

        verify(paymentService, times(1))
                .handleWebhook(webhook);
    }

    @Test
    void handleWebhook_shouldReturnSuccessResponse() {

        Webhook webhook = mock(Webhook.class);

        var response = paymentController.handleWebhook(webhook);

        assertNotNull(response);

        verify(paymentService).handleWebhook(webhook);
    }

    @Test
    void handleWebhook_shouldPropagateException_whenServiceFails() {

        Webhook webhook = mock(Webhook.class);

        doThrow(new RuntimeException("Invalid webhook"))
                .when(paymentService)
                .handleWebhook(webhook);

        assertThrows(
                RuntimeException.class,
                () -> paymentController.handleWebhook(webhook)
        );

        verify(paymentService).handleWebhook(webhook);
    }
}

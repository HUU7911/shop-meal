
package com.meal.payment.dto.response;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PaymentResponseTest {

    // 1. Kiểm tra khởi tạo PaymentResponse bằng Builder
    @Test
    void paymentResponse_ShouldBeCreatedSuccessfully() {

        LocalDateTime expiredAt = LocalDateTime.now();

        PaymentResponse response = PaymentResponse.builder()
                .paymentId("PAY123")
                .orderId("ORDER123")
                .orderCode(123456L)
                .amount(new BigDecimal("50000"))
                .checkoutUrl("https://payment.example.com/checkout")
                .status("PENDING")
                .expiredAt(expiredAt)
                .build();

        assertNotNull(response);
    }

    // 2. Kiểm tra các getter trả về đúng dữ liệu
    @Test
    void paymentResponse_ShouldReturnCorrectValues() {

        LocalDateTime expiredAt = LocalDateTime.now();
        BigDecimal amount = new BigDecimal("50000");

        PaymentResponse response = PaymentResponse.builder()
                .paymentId("PAY123")
                .orderId("ORDER123")
                .orderCode(123456L)
                .amount(amount)
                .checkoutUrl("https://payment.example.com/checkout")
                .status("PENDING")
                .expiredAt(expiredAt)
                .build();

        assertEquals("PAY123", response.paymentId());
        assertEquals("ORDER123", response.orderId());
        assertEquals(123456L, response.orderCode());
        assertEquals(amount, response.amount());
        assertEquals("https://payment.example.com/checkout",
                response.checkoutUrl());
        assertEquals("PENDING", response.status());
        assertEquals(expiredAt, response.expiredAt());
    }

    // 3. Kiểm tra Builder khi dữ liệu có giá trị null
    @Test
    void paymentResponse_ShouldAllowNullValues() {

        PaymentResponse response = PaymentResponse.builder()
                .paymentId(null)
                .orderId(null)
                .orderCode(null)
                .amount(null)
                .checkoutUrl(null)
                .status(null)
                .expiredAt(null)
                .build();

        assertNotNull(response);

        assertNull(response.paymentId());
        assertNull(response.orderId());
        assertNull(response.orderCode());
        assertNull(response.amount());
        assertNull(response.checkoutUrl());
        assertNull(response.status());
        assertNull(response.expiredAt());
    }

    // 4. Kiểm tra Builder với dữ liệu không đầy đủ
    @Test
    void paymentResponse_ShouldBeCreatedWithPartialData() {

        PaymentResponse response = PaymentResponse.builder()
                .paymentId("PAY123")
                .orderId("ORDER123")
                .build();

        assertNotNull(response);

        assertEquals("PAY123", response.paymentId());
        assertEquals("ORDER123", response.orderId());

        assertNull(response.orderCode());
        assertNull(response.amount());
        assertNull(response.checkoutUrl());
        assertNull(response.status());
        assertNull(response.expiredAt());
    }

    // 5. Kiểm tra hai PaymentResponse có cùng dữ liệu
    @Test
    void paymentResponse_ShouldBeEqual_WhenDataIsSame() {

        LocalDateTime expiredAt =
                LocalDateTime.of(2026, 12, 14, 15, 0);

        PaymentResponse response1 = PaymentResponse.builder()
                .paymentId("PAY123")
                .orderId("ORDER123")
                .orderCode(123456L)
                .amount(new BigDecimal("50000"))
                .checkoutUrl("https://payment.example.com/checkout")
                .status("PENDING")
                .expiredAt(expiredAt)
                .build();

        PaymentResponse response2 = PaymentResponse.builder()
                .paymentId("PAY123")
                .orderId("ORDER123")
                .orderCode(123456L)
                .amount(new BigDecimal("50000"))
                .checkoutUrl("https://payment.example.com/checkout")
                .status("PENDING")
                .expiredAt(expiredAt)
                .build();

        assertEquals(response1, response2);
        assertEquals(response1.hashCode(), response2.hashCode());
    }

    // 6. Kiểm tra hai PaymentResponse khác nhau
    @Test
    void paymentResponse_ShouldNotBeEqual_WhenDataIsDifferent() {

        PaymentResponse response1 = PaymentResponse.builder()
                .paymentId("PAY123")
                .orderId("ORDER123")
                .amount(new BigDecimal("50000"))
                .status("PENDING")
                .build();

        PaymentResponse response2 = PaymentResponse.builder()
                .paymentId("PAY456")
                .orderId("ORDER123")
                .amount(new BigDecimal("50000"))
                .status("PENDING")
                .build();

        assertNotEquals(response1, response2);
    }

    // 7. Kiểm tra phương thức toString
    @Test
    void paymentResponse_ShouldReturnStringRepresentation() {

        PaymentResponse response = PaymentResponse.builder()
                .paymentId("PAY123")
                .orderId("ORDER123")
                .amount(new BigDecimal("50000"))
                .status("PENDING")
                .build();

        String result = response.toString();

        assertNotNull(result);
        assertTrue(result.contains("PAY123"));
        assertTrue(result.contains("ORDER123"));
        assertTrue(result.contains("PENDING"));
    }

    // 8. Kiểm tra PaymentResponse với số tiền bằng 0
    @Test
    void paymentResponse_ShouldAcceptZeroAmount() {

        PaymentResponse response = PaymentResponse.builder()
                .paymentId("PAY123")
                .amount(BigDecimal.ZERO)
                .build();

        assertNotNull(response);
        assertEquals(BigDecimal.ZERO, response.amount());
    }
}

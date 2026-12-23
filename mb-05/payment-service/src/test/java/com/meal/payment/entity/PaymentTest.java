package com.meal.payment.entity;

import com.meal.contract.constant.PaymentStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PaymentTest {

    // 1. Kiểm tra khởi tạo Payment bằng constructor mặc định
    @Test
    void payment_ShouldBeCreatedWithDefaultConstructor() {

        Payment payment = new Payment();

        assertNotNull(payment);
    }

    // 2. Kiểm tra khởi tạo Payment bằng Builder
    @Test
    void payment_ShouldBeCreatedWithBuilder() {

        Payment payment = Payment.builder()
                .id(UUID.randomUUID())
                .orderId("ORDER123")
                .orderCode(123456L)
                .amount(new BigDecimal("50000"))
                .paymentLinkId("LINK123")
                .checkoutUrl("https://payment.example.com")
                .status(PaymentStatus.values()[0])
                .transactionReference("TRANS123")
                .createdAt(LocalDateTime.now())
                .expiredAt(LocalDateTime.now().plusHours(1))
                .paidAt(LocalDateTime.now())
                .build();

        assertNotNull(payment);
    }

    // 3. Kiểm tra Getter trả về đúng dữ liệu
    @Test
    void payment_ShouldReturnCorrectValues() {

        UUID id = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        LocalDateTime expiredAt = createdAt.plusHours(1);
        LocalDateTime paidAt = createdAt.plusMinutes(30);
        BigDecimal amount = new BigDecimal("50000");

        Payment payment = Payment.builder()
                .id(id)
                .orderId("ORDER123")
                .orderCode(123456L)
                .amount(amount)
                .paymentLinkId("LINK123")
                .checkoutUrl("https://payment.example.com")
                .status(PaymentStatus.values()[0])
                .transactionReference("TRANS123")
                .createdAt(createdAt)
                .expiredAt(expiredAt)
                .paidAt(paidAt)
                .build();

        assertEquals(id, payment.getId());
        assertEquals("ORDER123", payment.getOrderId());
        assertEquals(123456L, payment.getOrderCode());
        assertEquals(amount, payment.getAmount());
        assertEquals("LINK123", payment.getPaymentLinkId());
        assertEquals("https://payment.example.com",
                payment.getCheckoutUrl());
        assertEquals(PaymentStatus.values()[0], payment.getStatus());
        assertEquals("TRANS123", payment.getTransactionReference());
        assertEquals(createdAt, payment.getCreatedAt());
        assertEquals(expiredAt, payment.getExpiredAt());
        assertEquals(paidAt, payment.getPaidAt());
    }

    // 4. Kiểm tra Setter hoạt động chính xác
    @Test
    void payment_ShouldUpdateValuesWithSetter() {

        Payment payment = new Payment();

        UUID id = UUID.randomUUID();
        BigDecimal amount = new BigDecimal("100000");
        LocalDateTime now = LocalDateTime.now();

        payment.setId(id);
        payment.setOrderId("ORDER456");
        payment.setOrderCode(654321L);
        payment.setAmount(amount);
        payment.setPaymentLinkId("LINK456");
        payment.setCheckoutUrl("https://payment.example.com/new");
        payment.setStatus(PaymentStatus.values()[0]);
        payment.setTransactionReference("TRANS456");
        payment.setCreatedAt(now);
        payment.setExpiredAt(now.plusHours(2));
        payment.setPaidAt(now.plusMinutes(10));

        assertEquals(id, payment.getId());
        assertEquals("ORDER456", payment.getOrderId());
        assertEquals(654321L, payment.getOrderCode());
        assertEquals(amount, payment.getAmount());
        assertEquals("LINK456", payment.getPaymentLinkId());
        assertEquals("https://payment.example.com/new",
                payment.getCheckoutUrl());
        assertEquals(PaymentStatus.values()[0], payment.getStatus());
        assertEquals("TRANS456", payment.getTransactionReference());
        assertEquals(now, payment.getCreatedAt());
        assertEquals(now.plusHours(2), payment.getExpiredAt());
        assertEquals(now.plusMinutes(10), payment.getPaidAt());
    }

    // 5. Kiểm tra cập nhật trạng thái thanh toán
    @Test
    void payment_ShouldUpdateStatus() {

        Payment payment = new Payment();

        PaymentStatus status = PaymentStatus.values()[0];

        payment.setStatus(status);

        assertEquals(status, payment.getStatus());
    }

    // 6. Kiểm tra cập nhật số tiền
    @Test
    void payment_ShouldUpdateAmount() {

        Payment payment = new Payment();

        BigDecimal amount = new BigDecimal("200000");

        payment.setAmount(amount);

        assertEquals(amount, payment.getAmount());
    }

    // 7. Kiểm tra khởi tạo Payment với AllArgsConstructor
//    @Test
//    void payment_ShouldBeCreatedWithAllArgsConstructor() {
//
//        UUID id = UUID.randomUUID();
//        LocalDateTime now = LocalDateTime.now();
//
//        Payment payment = new Payment(
//                id,
//                "ORDER123",
//                123456L,
//                new BigDecimal("50000"),
//                "LINK123",
//                "https://payment.example.com",
//                PaymentStatus.values()[0],
//                "TRANS123",
//                now,
//                now.plusHours(1),
//                now.plusMinutes(30)
//        );
//
//        assertNotNull(payment);
//        assertEquals(id, payment.getId());
//        assertEquals("ORDER123", payment.getOrderId());
//        assertEquals(new BigDecimal("50000"), payment.getAmount());
//    }

    // 8. Kiểm tra Entity annotation
    @Test
    void payment_ShouldHaveEntityAnnotation() {

        assertTrue(
                Payment.class.isAnnotationPresent(Entity.class)
        );
    }

    // 9. Kiểm tra tên bảng payments
    @Test
    void payment_ShouldMapToPaymentsTable() {

        Table table = Payment.class.getAnnotation(Table.class);

        assertNotNull(table);
        assertEquals("payments", table.name());
    }

    // 10. Kiểm tra trường id là Primary Key
    @Test
    void payment_ShouldHaveIdAsPrimaryKey() throws Exception {

        Field field = Payment.class.getDeclaredField("id");

        assertTrue(field.isAnnotationPresent(Id.class));

        GeneratedValue generatedValue =
                field.getAnnotation(GeneratedValue.class);

        assertNotNull(generatedValue);
        assertEquals(GenerationType.UUID, generatedValue.strategy());
    }

    // 11. Kiểm tra orderId và orderCode không được null, phải unique
    @Test
    void payment_ShouldHaveUniqueAndNotNullOrderFields()
            throws Exception {

        Field orderIdField =
                Payment.class.getDeclaredField("orderId");

        Field orderCodeField =
                Payment.class.getDeclaredField("orderCode");

        Column orderIdColumn =
                orderIdField.getAnnotation(Column.class);

        Column orderCodeColumn =
                orderCodeField.getAnnotation(Column.class);

        assertNotNull(orderIdColumn);
        assertNotNull(orderCodeColumn);

        assertFalse(orderIdColumn.nullable());
        assertTrue(orderIdColumn.unique());

        assertFalse(orderCodeColumn.nullable());
        assertTrue(orderCodeColumn.unique());
    }

    // 12. Kiểm tra status được lưu dưới dạng String trong database
    @Test
    void payment_ShouldStoreStatusAsString() throws Exception {

        Field field = Payment.class.getDeclaredField("status");

        Enumerated enumerated =
                field.getAnnotation(Enumerated.class);

        assertNotNull(enumerated);
        assertEquals(EnumType.STRING, enumerated.value());
    }
}

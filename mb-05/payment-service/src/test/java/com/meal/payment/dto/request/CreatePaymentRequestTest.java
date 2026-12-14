
package com.meal.payment.dto.request;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CreatePaymentRequestTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        ValidatorFactory factory =
                Validation.buildDefaultValidatorFactory();

        validator = factory.getValidator();
    }

    // 1. Kiểm tra khởi tạo request thành công
    @Test
    void createPaymentRequest_ShouldBeCreated() {

        CreatePaymentRequest request =
                new CreatePaymentRequest(
                        "ORDER123",
                        new BigDecimal("2000")
                );

        assertNotNull(request);
        assertEquals("ORDER123", request.orderId());
        assertEquals(new BigDecimal("2000"), request.amount());
    }

    // 2. Kiểm tra request hợp lệ
    @Test
    void createPaymentRequest_ShouldBeValid_WhenDataIsCorrect() {

        CreatePaymentRequest request =
                new CreatePaymentRequest(
                        "ORDER123",
                        new BigDecimal("2000")
                );

        Set<ConstraintViolation<CreatePaymentRequest>> violations =
                validator.validate(request);

        assertTrue(violations.isEmpty());
    }

    // 3. Kiểm tra orderId là null
    @Test
    void createPaymentRequest_ShouldBeInvalid_WhenOrderIdIsNull() {

        CreatePaymentRequest request =
                new CreatePaymentRequest(
                        null,
                        new BigDecimal("2000")
                );

        Set<ConstraintViolation<CreatePaymentRequest>> violations =
                validator.validate(request);

        assertFalse(violations.isEmpty());

        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath()
                        .toString().equals("orderId")));
    }

    // 4. Kiểm tra orderId rỗng hoặc chỉ chứa khoảng trắng
    @Test
    void createPaymentRequest_ShouldBeInvalid_WhenOrderIdIsBlank() {

        CreatePaymentRequest request =
                new CreatePaymentRequest(
                        "   ",
                        new BigDecimal("2000")
                );

        Set<ConstraintViolation<CreatePaymentRequest>> violations =
                validator.validate(request);

        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath()
                        .toString().equals("orderId")));
    }

    // 5. Kiểm tra amount nhỏ hơn 1000
    @Test
    void createPaymentRequest_ShouldBeInvalid_WhenAmountIsBelowMinimum() {

        CreatePaymentRequest request =
                new CreatePaymentRequest(
                        "ORDER123",
                        new BigDecimal("999")
                );

        Set<ConstraintViolation<CreatePaymentRequest>> violations =
                validator.validate(request);

        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath()
                        .toString().equals("amount")));
    }

    // 6. Kiểm tra amount bằng đúng 1000
    @Test
    void createPaymentRequest_ShouldBeValid_WhenAmountEqualsMinimum() {

        CreatePaymentRequest request =
                new CreatePaymentRequest(
                        "ORDER123",
                        new BigDecimal("1000")
                );

        Set<ConstraintViolation<CreatePaymentRequest>> violations =
                validator.validate(request);

        assertTrue(violations.isEmpty());
    }

    // 7. Kiểm tra amount lớn hơn 1000
    @Test
    void createPaymentRequest_ShouldBeValid_WhenAmountIsAboveMinimum() {

        CreatePaymentRequest request =
                new CreatePaymentRequest(
                        "ORDER123",
                        new BigDecimal("50000")
                );

        Set<ConstraintViolation<CreatePaymentRequest>> violations =
                validator.validate(request);

        assertTrue(violations.isEmpty());
    }

    // 8. Kiểm tra amount bằng null
    @Test
    void createPaymentRequest_ShouldBeInvalid_WhenAmountIsNull() {

        CreatePaymentRequest request =
                new CreatePaymentRequest(
                        "ORDER123",
                        null
                );

        Set<ConstraintViolation<CreatePaymentRequest>> violations =
                validator.validate(request);

        // Phải có lỗi validation
        assertFalse(violations.isEmpty());

        // Lỗi phải nằm ở trường amount
        assertTrue(violations.stream()
                .anyMatch(v ->
                        v.getPropertyPath().toString().equals("amount")
                ));
    }
}

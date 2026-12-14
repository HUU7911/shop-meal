
package com.meal.payment.configuration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import vn.payos.PayOS;

import static org.junit.jupiter.api.Assertions.*;

class PayOSConfigTest {

    private PayOSConfig payOSConfig;

    private static final String CLIENT_ID = "test-client-id";
    private static final String API_KEY = "test-api-key";
    private static final String CHECKSUM_KEY = "test-checksum-key";

    @BeforeEach
    void setUp() {
        payOSConfig = new PayOSConfig();

        ReflectionTestUtils.setField(
                payOSConfig, "clientId", CLIENT_ID
        );

        ReflectionTestUtils.setField(
                payOSConfig, "apiKey", API_KEY
        );

        ReflectionTestUtils.setField(
                payOSConfig, "checksumKey", CHECKSUM_KEY
        );
    }

    // 1. Kiểm tra PayOSConfig được khởi tạo
    @Test
    void payOSConfig_ShouldBeCreated() {
        assertNotNull(payOSConfig);
    }

    // 2. Kiểm tra phương thức payOS() tạo được đối tượng PayOS
    @Test
    void payOS_ShouldReturnPayOSInstance() {

        PayOS payOS = payOSConfig.payOS();

        assertNotNull(payOS);
        assertInstanceOf(PayOS.class, payOS);
    }

    // 3. Kiểm tra gọi payOS() nhiều lần đều tạo được đối tượng
    @Test
    void payOS_ShouldCreatePayOSInstance_WhenCalledMultipleTimes() {

        PayOS firstPayOS = payOSConfig.payOS();
        PayOS secondPayOS = payOSConfig.payOS();

        assertNotNull(firstPayOS);
        assertNotNull(secondPayOS);
    }

    // 4. Kiểm tra cấu hình có các annotation cần thiết
    @Test
    void payOSConfig_ShouldHaveConfigurationAnnotation() {

        assertTrue(
                PayOSConfig.class.isAnnotationPresent(
                        org.springframework.context.annotation.Configuration.class
                )
        );
    }

    // 5. Kiểm tra phương thức payOS() có annotation @Bean
    @Test
    void payOS_ShouldHaveBeanAnnotation() throws Exception {

        assertTrue(
                PayOSConfig.class
                        .getMethod("payOS")
                        .isAnnotationPresent(
                                org.springframework.context.annotation.Bean.class
                        )
        );
    }
}

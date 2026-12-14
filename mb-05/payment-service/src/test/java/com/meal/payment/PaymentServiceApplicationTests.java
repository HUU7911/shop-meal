
package com.meal.payment;

import com.meal.payment.service.PaymentExpirationScheduler;
import com.meal.payment.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:payment_test;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"eureka.client.enabled=false",
		"spring.cloud.discovery.enabled=false",
		"payos.client-id=test-client-id",
		"payos.api-key=test-api-key",
		"payos.checksum-key=test-checksum-key"
})
class PaymentServiceApplicationTests {

	@Autowired
	private PaymentService paymentService;

	@Autowired
	private PaymentExpirationScheduler paymentExpirationScheduler;

	@Test
	void contextLoads() {
	}

	@Test
	void paymentServiceBeanShouldBeCreated() {
		assertNotNull(paymentService);
	}

	@Test
	void paymentExpirationSchedulerBeanShouldBeCreated() {
		assertNotNull(paymentExpirationScheduler);
	}
}

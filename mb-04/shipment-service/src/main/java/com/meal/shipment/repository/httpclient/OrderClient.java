package com.meal.shipment.repository.httpclient;

import com.meal.shipment.configuration.AuthenticationRequestInterceptor;
import org.springframework.cloud.openfeign.FeignClient;

@FeignClient(
        value = "order-service",
        configuration = {AuthenticationRequestInterceptor.class}
)
public interface OrderClient {
}

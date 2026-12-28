package com.meal.tracking.repository.client;

import com.meal.contract.common.ApiResponse;
import com.meal.tracking.configuration.AuthenticationRequestInterceptor;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(value = "order-service", path = "/order",
        configuration = AuthenticationRequestInterceptor.class)
public interface OrderClient {
    @GetMapping("/{id}")
    ApiResponse<Object> getMyOrder(@PathVariable("id") String id);
}
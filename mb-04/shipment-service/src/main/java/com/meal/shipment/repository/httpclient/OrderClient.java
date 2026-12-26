package com.meal.shipment.repository.httpclient;

import com.meal.contract.common.ApiResponse;
import com.meal.shipment.configuration.AuthenticationRequestInterceptor;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(value = "order-service", path = "/order",
        configuration = AuthenticationRequestInterceptor.class)
public interface OrderClient {

    // order-service chỉ trả đơn nếu nó thuộc về người đang đăng nhập
    @GetMapping("/{id}")
    ApiResponse<Object> getMyOrder(@PathVariable("id") String id);
}
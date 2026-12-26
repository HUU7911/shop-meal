package com.meal.shipment.controller;

import com.meal.contract.common.ApiResponse;
import com.meal.shipment.dto.response.Location;
import com.meal.shipment.dto.response.TrackingResponse;
import com.meal.shipment.service.DriverLocationService;
import com.meal.shipment.service.TrackingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class TrackingController {

    private final DriverLocationService locations;
    private final TrackingService tracking;

    @PutMapping("/location")
    public ApiResponse<Void> update(@Valid @RequestBody Location location, Authentication auth) {
        locations.save(auth.getName(), location);
        return ApiResponse.<Void>builder().build();
    }

    @GetMapping("/track/{orderId}")
    public ApiResponse<TrackingResponse> track(@PathVariable("orderId") String orderId) {
        return ApiResponse.<TrackingResponse>builder()
                .results(tracking.track(orderId))
                .build();
    }
}
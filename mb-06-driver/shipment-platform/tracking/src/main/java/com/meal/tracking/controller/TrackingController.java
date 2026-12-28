package com.meal.tracking.controller;

import com.meal.contract.common.ApiResponse;
import com.meal.contract.dto.Location;
import com.meal.core.dto.response.TrackingResponse;
import com.meal.tracking.service.DriverLocationService;
import com.meal.tracking.service.TrackingService;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TrackingController {

    DriverLocationService locations;
    TrackingService tracking;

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
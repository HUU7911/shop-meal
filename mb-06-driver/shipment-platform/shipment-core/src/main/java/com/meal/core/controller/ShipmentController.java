package com.meal.core.controller;

import com.meal.contract.common.ApiResponse;
import com.meal.contract.common.PageResponse;
import com.meal.contract.constant.DeliveryStatus;
import com.meal.core.dto.request.CreateDeliveryRequest;
import com.meal.core.dto.response.DeliveryResponse;
import com.meal.core.service.ShipmentService;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ShipmentController {

    ShipmentService service;

    @PostMapping("/admin/deliveries")
    public ApiResponse<DeliveryResponse> create(@Valid @RequestBody CreateDeliveryRequest request) {
        return ApiResponse.<DeliveryResponse>builder()
                .results(service.create(request))
                .build();
    }

    @GetMapping("/admin/deliveries")
    public ApiResponse<PageResponse<DeliveryResponse>> byStatus(
            @RequestParam(name = "status", defaultValue = "SEARCHING") DeliveryStatus status,
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {
        return ApiResponse.<PageResponse<DeliveryResponse>>builder()
                .results(service.byStatus(status, page, size))
                .build();
    }

    @PostMapping("/admin/deliveries/{id}/cancel")
    public ApiResponse<DeliveryResponse> cancel(@PathVariable("id") Long id) {
        return ApiResponse.<DeliveryResponse>builder()
                .results(service.cancel(id))
                .build();
    }

    @GetMapping("/available")
    public ApiResponse<PageResponse<DeliveryResponse>> available(
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {
        return ApiResponse.<PageResponse<DeliveryResponse>>builder()
                .results(service.available(page, size))
                .build();
    }

    @GetMapping("/my")
    public ApiResponse<PageResponse<DeliveryResponse>> mine(
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {
        return ApiResponse.<PageResponse<DeliveryResponse>>builder()
                .results(service.mine(page, size))
                .build();
    }

    @PostMapping("/{id}/accept")
    public ApiResponse<DeliveryResponse> accept(@PathVariable("id") Long id) {
        return ApiResponse.<DeliveryResponse>builder()
                .results(service.accept(id))
                .build();
    }

    @PostMapping("/{id}/release")
    public ApiResponse<DeliveryResponse> release(@PathVariable("id") Long id) {
        return ApiResponse.<DeliveryResponse>builder()
                .results(service.updateMine(id, DeliveryStatus.SEARCHING))
                .build();
    }

    @PostMapping("/{id}/picked-up")
    public ApiResponse<DeliveryResponse> pickedUp(@PathVariable("id") Long id) {
        return ApiResponse.<DeliveryResponse>builder()
                .results(service.updateMine(id, DeliveryStatus.PICKED_UP))
                .build();
    }

    @PostMapping("/{id}/delivered")
    public ApiResponse<DeliveryResponse> delivered(@PathVariable("id") Long id) {
        return ApiResponse.<DeliveryResponse>builder()
                .results(service.updateMine(id, DeliveryStatus.DELIVERED))
                .build();
    }

    @PostMapping("/{id}/failed")
    public ApiResponse<DeliveryResponse> failed(@PathVariable("id") Long id) {
        return ApiResponse.<DeliveryResponse>builder()
                .results(service.updateMine(id, DeliveryStatus.FAILED))
                .build();
    }
}
package com.meal.profile.controller;

import com.meal.contract.common.ApiResponse;
import com.meal.profile.dto.request.AddressRequest;
import com.meal.profile.dto.request.AddressUpdateRequest;
import com.meal.profile.dto.response.AddressResponse;
import com.meal.profile.service.AddressService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/address")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AddressController {

    AddressService addressService;

    @PostMapping("/create")
    ApiResponse<AddressResponse> createAddress(@RequestBody AddressRequest request) {
        return ApiResponse.<AddressResponse>builder()
                .results(addressService.createAddress(request))
                .build();
    }

    @GetMapping
    ApiResponse<List<AddressResponse>> getAllAddress() {
        return ApiResponse.<List<AddressResponse>>builder()
                .results(addressService.getAllAddress())
                .build();
    }

    @PutMapping("/update/{addressId}")
    ApiResponse<AddressResponse> updateResponse(@PathVariable String addressId, @RequestBody AddressUpdateRequest request) {
        return ApiResponse.<AddressResponse>builder()
                .results(addressService.updateAddress(addressId, request))
                .build();
    }

    @DeleteMapping("/delete/{addressId}")
    ApiResponse<Void> deleteAddress(@PathVariable String addressId) {
        addressService.deleteAddress(addressId);
        return ApiResponse.<Void>builder()
                .message("message has been deleted")
                .build();
    }
}

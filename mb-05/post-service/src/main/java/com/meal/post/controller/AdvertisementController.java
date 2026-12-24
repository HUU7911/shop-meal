package com.meal.post.controller;

import com.meal.contract.common.ApiResponse;
import com.meal.contract.common.PageResponse;
import com.meal.post.dto.response.AdvertisementResponse;
import com.meal.post.service.AdvertisementService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/advertisements")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AdvertisementController {

    AdvertisementService advertisementService;

    @PostMapping(consumes = "multipart/form-data")
    public ApiResponse<AdvertisementResponse> uploadAd(@RequestPart("file") MultipartFile file) throws IOException {
        return ApiResponse.<AdvertisementResponse>builder()
                .results(advertisementService.uploadAd(file))
                .build();
    }

    @GetMapping
    public ApiResponse<PageResponse<AdvertisementResponse>> getAll(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.<PageResponse<AdvertisementResponse>>builder()
                .results(advertisementService.getAll(page, size))
                .build();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteAd(@PathVariable String id) {
        advertisementService.deleteAd(id);
        return ApiResponse.<Void>builder()
                .message("Advertisement deleted successfully")
                .build();
    }

    @DeleteMapping("/my/{id}")
    public ApiResponse<Void> deleteMyAd(@PathVariable String id) {
        advertisementService.deleteMyAd(id);
        return ApiResponse.<Void>builder()
                .message("Advertisement deleted successfully")
                .build();
    }
}
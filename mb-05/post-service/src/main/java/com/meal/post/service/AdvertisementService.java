package com.meal.post.service;

import com.meal.contract.common.PageResponse;
import com.meal.post.dto.response.AdvertisementResponse;
import com.meal.post.entity.Advertisement;
import com.meal.post.exception.AppException;
import com.meal.post.exception.ErrorCode;
import com.meal.post.mapper.AdvertisementMapper;
import com.meal.post.repository.AdvertisementRepository;
import com.meal.post.repository.httpclient.FileClient;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AdvertisementService {

    ObjectMapper objectMapper;
    AdvertisementRepository advertisementRepository;
    AdvertisementMapper advertisementMapper;
    FileClient fileClient;

    @Transactional
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
    public AdvertisementResponse uploadAd(MultipartFile file) throws IOException {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        var adUrl = fileClient.uploadMedia(file);

        Advertisement advertisement = Advertisement.builder()
                .userId(userId)
                .url(adUrl.getResults().getUrl())
                .createdAt(new java.util.Date())
                .modifiedAt(new java.util.Date())
                .build();

        advertisement = advertisementRepository.save(advertisement);

        return advertisementMapper.toAdvertisementResponse(advertisement);
    }

    public PageResponse<AdvertisementResponse> getAll(int page, int size) {
        Sort sort = Sort.by("modifiedAt").descending();
        Pageable pageable = PageRequest.of(page-1, size, sort);
        var pageData = advertisementRepository.findAll(pageable);

        return PageResponse.<AdvertisementResponse>builder()
                .currentPage(page)
                .pageSize(pageData.getSize())
                .totalPage(pageData.getTotalPages())
                .totalElements(pageData.getTotalElements())
                .data(pageData.stream()
                        .map(advertisementMapper::toAdvertisementResponse)
                        .toList()
                ).build();
    }

    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
    public void deleteMyAd(String id) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();

        var ad = advertisementRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.AD_NOT_FOUND));

        if (!userId.equals(ad.getUserId())) {
            throw new AppException(ErrorCode.YOU_CAN_NOT_OWNER_AD);
        }

        advertisementRepository.delete(ad);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void deleteAd(String id) {
        advertisementRepository.deleteById(id);
    }
}

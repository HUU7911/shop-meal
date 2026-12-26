package com.meal.product.service;

import com.meal.contract.common.PageResponse;
import com.meal.contract.event.CategoryEvent;
import com.meal.contract.event.ProductEvent;
import com.meal.product.dto.request.FoodRequest;
import com.meal.product.dto.request.FoodUpdateRequest;
import com.meal.product.dto.response.FoodInfoResponse;
import com.meal.product.dto.response.FoodResponse;
import com.meal.product.dto.response.FoodSnapshotResponse;
import com.meal.product.entity.Category;
import com.meal.product.exception.AppException;
import com.meal.product.exception.ErrorCode;
import com.meal.product.mapper.FoodMapper;
import com.meal.product.repository.CategoryRepository;
import com.meal.product.repository.FoodRepository;
import com.meal.product.repository.httpclient.FileClient;
import com.meal.product.repository.httpclient.PostClient;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class FoodService {

    FoodMapper foodMapper;
    CategoryRepository categoryRepository;
    FoodRepository foodRepository;
    FileClient fileClient;
    PostClient postClient;
    KafkaTemplate<String, ProductEvent> kafkaTemplate;

    @CacheEvict(cacheNames = "productList", allEntries = true)
    public FoodResponse createFood(FoodRequest request, List<MultipartFile> files) {
        if (foodRepository.existsByName(request.name())){
            throw new AppException(ErrorCode.PRODUCT_EXIST);
        }

        var food = foodMapper.toFood(request);
        HashSet<Category> categories = new HashSet<>(categoryRepository.findAllById(request.categories()));
        food.setCategories(categories);
        food.setCreatedDate(Instant.now());

        if (request.images() == null || request.images().isEmpty()) {
            throw new AppException(ErrorCode.PRODUCT_IMAGE_REQUIRED);
        }

        var response = files.stream()
                .map(file -> fileClient.upload(file).getResults().getUrl())
                .collect(Collectors.toCollection(ArrayList::new));
        food.setImages(response);

        food = foodRepository.save(food);

        var categoryEvent = food.getCategories().stream().map(category -> {
            CategoryEvent c = CategoryEvent.builder()
                    .name(category.getName())
                    .description(category.getDescription())
                    .build();
            return c;
        }).collect(Collectors.toSet());
        ProductEvent productEvent = ProductEvent.builder()
                .eventType("CREATED")
                .id(food.getId())
                .name(food.getName())
                .size(food.getSize())
                .price(food.getPrice())
                .type(food.getType())
                .timeWork(food.getTimeWork())
                .description(food.getDescription())
                .images(food.getImages())
                .position(food.getPosition())
                .categories(categoryEvent)
                .build();

        publishProductEvent(productEvent);

        return foodMapper.toFoodResponse(food);
    }

    @Caching(evict = {
            @CacheEvict(cacheNames = "products", key = "#id"),
            @CacheEvict(cacheNames = "productList", allEntries = true)
    })
    public FoodResponse updateFood(String id, FoodUpdateRequest request) {
        var food = foodRepository.findById(id).orElseThrow(
                () -> new AppException(ErrorCode.PRODUCT_NOT_FOUND)
        );

        foodMapper.updateFood(food, request);

        if (request.categories() != null) {
            food.setCategories(new HashSet<>(categoryRepository.findAllById(request.categories())));
        }

        if (request.images() != null) {
            var images = request.images().stream()
                    .filter(file -> !file.isEmpty())
                    .map(file -> fileClient.upload(file).getResults().getUrl())
                    .collect(Collectors.toCollection(ArrayList::new));
            if (!images.isEmpty()) {
                food.setImages(images);
            }
        }
        food = foodRepository.save(food);

        var categoryEvent = food.getCategories().stream().map(category -> {
            CategoryEvent c = CategoryEvent.builder()
                    .name(category.getName())
                    .description(category.getDescription())
                    .build();
            return c;
        }).collect(Collectors.toSet());

        ProductEvent productEvent = ProductEvent.builder()
                .eventType("UPDATE_PRODUCT")
                .id(food.getId())
                .name(food.getName())
                .size(food.getSize())
                .price(food.getPrice())
                .timeWork(food.getTimeWork())
                .description(food.getDescription())
                .images(food.getImages())
                .position(food.getPosition())
                .type(food.getType())
                .categories(categoryEvent)
                .build();

        publishProductEvent(productEvent);

        return foodMapper.toFoodResponse(food);
    }

    public FoodInfoResponse findFoodInfoById(String id) {
        var response = foodRepository.findFoodInfoById(id).orElseThrow(
                () -> new AppException(ErrorCode.PRODUCT_NOT_FOUND)
        );

        return FoodInfoResponse.builder()
                .id(id)
                .name(response.name())
                .build();
    }

    @Cacheable(cacheNames = "products", key = "#id", sync = true)
    public FoodResponse getFoodById(String id) {
        var food = foodRepository.findById(id).orElseThrow(
                () -> new AppException(ErrorCode.PRODUCT_NOT_FOUND)
        );

        return foodMapper.toFoodResponse(food);
    }

    public FoodSnapshotResponse getFoodSnapshotById(String id) {
        var food = foodRepository.findById(id).orElseThrow(
                () -> new AppException(ErrorCode.PRODUCT_NOT_FOUND)
        );

        String image = (Objects.isNull(food.getImages()) || food.getImages().isEmpty())
                ? null
                : food.getImages().getFirst();

        return FoodSnapshotResponse.builder()
                .id(food.getId())
                .name(food.getName())
                .size(food.getSize())
                .price(food.getPrice())
                .image(image)
                .build();
    }

    @Cacheable(
            cacheNames = "productList",
            key = "'page:' + #page + ':size:' + #size ",
            sync = true
    )
    public PageResponse<FoodResponse> findAllFood(int page, int size) {

        Sort sort = Sort.by(Sort.Direction.DESC, "createdDate").descending();
        Pageable pageable = PageRequest.of(page - 1, size, sort);
        var pageData = foodRepository.findAll(pageable);

        return PageResponse.<FoodResponse>builder()
                .currentPage(page)
                .pageSize(pageData.getSize())
                .totalPage(pageData.getTotalPages())
                .totalElements(pageData.getTotalElements())
                .data(pageData.getContent().stream()
                        .map(foodMapper::toFoodResponse).toList()
                )
                .build();
    }

    @Caching(evict = {
            @CacheEvict(cacheNames = "products", key = "#id"),
            @CacheEvict(cacheNames = "productList", allEntries = true)
    })
    public void deleteFoodById(String id) {
        foodRepository.deleteById(id);

        ProductEvent productEvent = ProductEvent.builder()
                .eventType("DELETED")
                .id(id)
                .build();

        try {
            postClient.deleteProduct(id);
        } catch (Exception e) {
            log.error("Could not delete posts of product {}", id, e);
        }

        publishProductEvent(productEvent);
    }

    private void publishProductEvent(ProductEvent productEvent) {
        try {
            kafkaTemplate.send("product-event", productEvent)
                    .whenComplete((result, e) -> {
                        if (e != null) {
                            log.error("Publish product event failed: {}", productEvent, e);
                        }
                    });
        } catch (Exception e) {
            log.error("Publish product event failed: {}", productEvent, e);
        }
    }
}

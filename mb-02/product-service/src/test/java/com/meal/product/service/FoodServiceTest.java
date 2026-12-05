package com.meal.product.service;

import com.meal.contract.common.PageResponse;
import com.meal.even.dto.ProductEvent;
import com.meal.product.dto.request.FoodRequest;
import com.meal.product.dto.request.FoodUpdateRequest;
import com.meal.product.dto.response.FoodResponse;
import com.meal.product.dto.response.FoodSnapshotResponse;
import com.meal.product.entity.Food;
import com.meal.product.exception.AppException;
import com.meal.product.mapper.FoodMapper;
import com.meal.product.repository.CategoryRepository;
import com.meal.product.repository.FoodRepository;
import com.meal.product.repository.httpclient.FileClient;
import com.meal.product.repository.httpclient.PostClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FoodServiceTest {

    @Mock
    FoodMapper foodMapper;

    @Mock
    CategoryRepository categoryRepository;

    @Mock
    FoodRepository foodRepository;

    @Mock
    FileClient fileClient;

    @Mock
    PostClient postClient;

    @Mock
    KafkaTemplate<String, ProductEvent> kafkaTemplate;

    @InjectMocks
    FoodService foodService;

    Food food;
    FoodResponse foodResponse;

    @BeforeEach
    void setUp() {
        food = mock(Food.class);
        foodResponse = mock(FoodResponse.class);
    }

    // ==================== CREATE FOOD ====================

    @Test
    void createFood_WhenProductAlreadyExists_ShouldThrowException() {
        FoodRequest request = mock(FoodRequest.class);
        when(request.name()).thenReturn("Hamburger");
        when(foodRepository.existsByName("Hamburger")).thenReturn(true);

        assertThrows(AppException.class,
                () -> foodService.createFood(request, null));

        verify(foodRepository).existsByName("Hamburger");
        verifyNoInteractions(foodMapper, categoryRepository, fileClient, kafkaTemplate);
        verify(foodRepository, never()).save(any());
    }

    // ==================== UPDATE FOOD ====================

    @Test
    void updateFood_WhenProductNotFound_ShouldThrowException() {
        when(foodRepository.findById("food-1")).thenReturn(Optional.empty());

        assertThrows(AppException.class,
                () -> foodService.updateFood("food-1", mock(FoodUpdateRequest.class), null));

        verify(foodRepository).findById("food-1");
        verifyNoInteractions(foodMapper, fileClient, kafkaTemplate);
        verify(foodRepository, never()).save(any());
    }

    // ==================== FIND FOOD INFO ====================

    @Test
    void findFoodInfoById_WhenProductNotFound_ShouldThrowException() {
        when(foodRepository.findFoodInfoById("food-1")).thenReturn(Optional.empty());

        assertThrows(AppException.class,
                () -> foodService.findFoodInfoById("food-1"));

        verify(foodRepository).findFoodInfoById("food-1");
    }

    // ==================== GET FOOD BY ID ====================

    @Test
    void getFoodById_WhenProductExists_ShouldReturnFoodResponse() {
        when(foodRepository.findById("food-1")).thenReturn(Optional.of(food));
        when(foodMapper.toFoodResponse(food)).thenReturn(foodResponse);

        FoodResponse result = foodService.getFoodById("food-1");

        assertThat(result).isNotNull();
        assertThat(result).isEqualTo(foodResponse);

        verify(foodRepository).findById("food-1");
        verify(foodMapper).toFoodResponse(food);
    }

    @Test
    void getFoodById_WhenProductNotFound_ShouldThrowException() {
        when(foodRepository.findById("food-1")).thenReturn(Optional.empty());

        assertThrows(AppException.class,
                () -> foodService.getFoodById("food-1"));

        verify(foodRepository).findById("food-1");
        verifyNoInteractions(foodMapper);
    }

    // ==================== GET FOOD SNAPSHOT ====================

    @Test
    void getFoodSnapshotById_WhenProductExistsWithImage_ShouldReturnSnapshot() {
        when(foodRepository.findById("food-1")).thenReturn(Optional.of(food));
        when(food.getId()).thenReturn("food-1");
        when(food.getName()).thenReturn("Hamburger");
        when(food.getSize()).thenReturn(List.of("S", "M", "L"));
        when(food.getPrice()).thenReturn(List.of(
                BigDecimal.valueOf(30000),
                BigDecimal.valueOf(40000)
        ));
        when(food.getImages()).thenReturn(List.of("https://example.com/food.webp"));

        FoodSnapshotResponse result = foodService.getFoodSnapshotById("food-1");

        assertThat(result.id()).isEqualTo("food-1");
        assertThat(result.name()).isEqualTo("Hamburger");
        assertThat(result.size()).containsExactly("S", "M", "L");
        assertThat(result.price()).hasSize(2);
        assertThat(result.image()).isEqualTo("https://example.com/food.webp");

        verify(foodRepository).findById("food-1");
    }

    @Test
    void getFoodSnapshotById_WhenProductHasNoImage_ShouldReturnNullImage() {
        when(foodRepository.findById("food-1")).thenReturn(Optional.of(food));
        when(food.getId()).thenReturn("food-1");
        when(food.getName()).thenReturn("Hamburger");
        when(food.getSize()).thenReturn(List.of("M"));
        when(food.getPrice()).thenReturn(List.of(BigDecimal.valueOf(30000)));
        when(food.getImages()).thenReturn(List.of());

        FoodSnapshotResponse result = foodService.getFoodSnapshotById("food-1");

        assertThat(result).isNotNull();
        assertThat(result.image()).isNull();
    }

    @Test
    void getFoodSnapshotById_WhenImagesIsNull_ShouldReturnNullImage() {
        when(foodRepository.findById("food-1")).thenReturn(Optional.of(food));
        when(food.getImages()).thenReturn(null);

        FoodSnapshotResponse result = foodService.getFoodSnapshotById("food-1");

        assertThat(result.image()).isNull();
    }

    @Test
    void getFoodSnapshotById_WhenProductNotFound_ShouldThrowException() {
        when(foodRepository.findById("food-1")).thenReturn(Optional.empty());

        assertThrows(AppException.class,
                () -> foodService.getFoodSnapshotById("food-1"));

        verify(foodRepository).findById("food-1");
    }

    // ==================== FIND ALL FOOD ====================

    @Test
    void findAllFood_WhenProductsExist_ShouldReturnPageResponse() {
        int page = 1;
        int size = 10;

        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by(Sort.Direction.DESC, "createdDate")
        );

        List<Food> foods = List.of(food);
        PageImpl<Food> pageData = new PageImpl<>(foods, pageable, 1);

        when(foodRepository.findAll(any(Pageable.class))).thenReturn(pageData);
        when(foodMapper.toFoodResponse(food)).thenReturn(foodResponse);

        PageResponse<FoodResponse> result = foodService.findAllFood(page, size);

        assertThat(result).isNotNull();
        assertThat(result.getCurrentPage()).isEqualTo(1);
        assertThat(result.getPageSize()).isEqualTo(10);
        assertThat(result.getTotalPage()).isEqualTo(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getData()).hasSize(1);
        assertThat(result.getData().getFirst()).isEqualTo(foodResponse);

        verify(foodRepository).findAll(any(Pageable.class));
        verify(foodMapper).toFoodResponse(food);
    }

    @Test
    void findAllFood_WhenNoProducts_ShouldReturnEmptyPage() {
        int page = 1;
        int size = 10;

        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by(Sort.Direction.DESC, "createdDate")
        );

        when(foodRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        PageResponse<FoodResponse> result = foodService.findAllFood(page, size);

        assertThat(result).isNotNull();
        assertThat(result.getData()).isEmpty();
        assertThat(result.getTotalElements()).isZero();
        assertThat(result.getTotalPage()).isZero();

        verify(foodRepository).findAll(any(Pageable.class));
        verifyNoInteractions(foodMapper);
    }

    // ==================== DELETE FOOD ====================

    @Test
    void deleteFoodById_WhenProductExists_ShouldDeleteAndPublishEvent() {
        String id = "food-1";

        foodService.deleteFoodById(id);

        verify(foodRepository).deleteById(id);
        verify(postClient).deleteProduct(id);

        verify(kafkaTemplate).send(
                eq("product-event"),
                argThat(event ->
                        event != null
                                && event.getId().equals(id)
                                && event.getEventType().equals("DELETED")
                )
        );
    }

    // ==================== KAFKA ERROR ====================

    @Test
    void deleteFoodById_WhenKafkaUnavailable_ShouldThrowAppException() {
        String id = "food-1";

        doThrow(new RuntimeException("Kafka unavailable"))
                .when(kafkaTemplate)
                .send(eq("product-event"), any(ProductEvent.class));

        assertThrows(AppException.class,
                () -> foodService.deleteFoodById(id));

        verify(foodRepository).deleteById(id);
        verify(postClient).deleteProduct(id);
        verify(kafkaTemplate).send(eq("product-event"), any(ProductEvent.class));
    }
}

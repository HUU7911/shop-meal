package com.meal.product.service;

import com.meal.contract.common.ApiResponse;
import com.meal.contract.common.PageResponse;
import com.meal.contract.constant.Type;
import com.meal.contract.event.ProductEvent;
import com.meal.product.dto.request.FoodRequest;
import com.meal.product.dto.request.FoodUpdateRequest;
import com.meal.product.dto.response.FileResponse;
import com.meal.product.dto.response.FoodInfoResponse;
import com.meal.product.dto.response.FoodResponse;
import com.meal.product.dto.response.FoodSnapshotResponse;
import com.meal.product.entity.Category;
import com.meal.product.entity.Food;
import com.meal.product.exception.AppException;
import com.meal.product.exception.ErrorCode;
import com.meal.product.mapper.FoodMapper;
import com.meal.product.repository.CategoryRepository;
import com.meal.product.repository.FoodRepository;
import com.meal.product.repository.httpclient.FileClient;
import com.meal.product.repository.httpclient.PostClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class FoodServiceTest {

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

    private Category burgerCategory;
    private Food sampleFood;
    private FoodResponse sampleFoodResponse;
    private MockMultipartFile sampleFile;

    @BeforeEach
    void setUp() {
        burgerCategory = Category.builder()
                .name("Burger")
                .description("Fast food burgers")
                .build();

        sampleFood = Food.builder()
                .id("food-001")
                .name("Cheese Burger")
                .position("A1")
                .timeWork("15 mins")
                .description("Delicious beef burger with cheese")
                .size(List.of("M", "L"))
                .price(List.of(BigDecimal.valueOf(50000), BigDecimal.valueOf(70000)))
                .images(List.of("http://localhost:8888/file/media/download/burger.jpg"))
                .type(Type.FOOD)
                .createdDate(Instant.parse("2026-12-01T10:00:00Z"))
                .categories(Set.of(burgerCategory))
                .build();

        sampleFoodResponse = new FoodResponse(
                sampleFood.getId(),
                sampleFood.getName(),
                sampleFood.getPosition(),
                sampleFood.getTimeWork(),
                sampleFood.getDescription(),
                sampleFood.getSize(),
                sampleFood.getPrice(),
                sampleFood.getImages(),
                sampleFood.getType(),
                sampleFood.getCategories(),
                sampleFood.getCreatedDate()
        );

        sampleFile = new MockMultipartFile(
                "file",
                "burger.jpg",
                "image/jpeg",
                "dummy-image-content".getBytes()
        );
    }

    @Test
    @DisplayName("createFood - Tạo món ăn thành công và gửi Kafka CREATED")
    void createFood_success() {
        FoodRequest request = new FoodRequest(
                null, "Cheese Burger", "A1", "15 mins",
                "Delicious beef burger with cheese",
                List.of("M", "L"),
                List.of(BigDecimal.valueOf(50000), BigDecimal.valueOf(70000)),
                null, Type.FOOD, Set.of("Burger"), null
        );

        FileResponse uploadedFile = FileResponse.builder()
                .originalFileName("burger.jpg")
                .url("http://localhost:8888/file/media/download/burger.jpg")
                .build();

        when(foodRepository.existsByName("Cheese Burger")).thenReturn(false);
        when(foodMapper.toFood(request)).thenReturn(sampleFood);
        when(categoryRepository.findAllById(Set.of("Burger"))).thenReturn(List.of(burgerCategory));
        when(fileClient.upload(sampleFile)).thenReturn(ApiResponse.<FileResponse>builder().results(uploadedFile).build());
        when(foodRepository.save(any(Food.class))).thenReturn(sampleFood);
        when(foodMapper.toFoodResponse(sampleFood)).thenReturn(sampleFoodResponse);

        FoodResponse result = foodService.createFood(request, sampleFile);

        assertNotNull(result);
        assertEquals("food-001", result.id());
        assertEquals("Cheese Burger", result.name());

        ArgumentCaptor<ProductEvent> eventCaptor = ArgumentCaptor.forClass(ProductEvent.class);
        verify(kafkaTemplate).send(eq("product-event"), eventCaptor.capture());
        assertEquals("CREATED", eventCaptor.getValue().getEventType());
    }

    @Test
    @DisplayName("createFood - Trùng tên món ném AppException(PRODUCT_EXIST)")
    void createFood_whenNameExists_throwsProductExist() {
        FoodRequest request = new FoodRequest(
                null, "Cheese Burger", "A1", "15 mins", "Desc",
                List.of("M"), List.of(BigDecimal.TEN), null, Type.FOOD, Set.of("Burger"), null
        );

        when(foodRepository.existsByName("Cheese Burger")).thenReturn(true);

        AppException ex = assertThrows(AppException.class, () -> foodService.createFood(request, sampleFile));
        assertEquals(ErrorCode.PRODUCT_EXIST, ex.getErrorCode());
    }

    @Test
    @DisplayName("updateFood - Cập nhật thành công và gửi Kafka UPDATE_PRODUCT")
    void updateFood_success() {
        FoodUpdateRequest updateRequest = new FoodUpdateRequest(
                "Double Cheese Burger", "A2", "20 mins",
                List.of("L"), List.of(BigDecimal.valueOf(85000)),
                null, Type.FOOD, Set.of("Burger")
        );

        FileResponse uploaded = FileResponse.builder()
                .originalFileName("new.jpg")
                .url("http://localhost:8888/file/media/download/new.jpg")
                .build();

        when(foodRepository.findById("food-001")).thenReturn(Optional.of(sampleFood));
        when(fileClient.upload(sampleFile)).thenReturn(ApiResponse.<FileResponse>builder().results(uploaded).build());
        when(foodRepository.save(sampleFood)).thenReturn(sampleFood);
        when(foodMapper.toFoodResponse(sampleFood)).thenReturn(sampleFoodResponse);

        FoodResponse result = foodService.updateFood("food-001", updateRequest, sampleFile);

        assertNotNull(result);
        verify(foodMapper).updateFood(sampleFood, updateRequest);
        verify(kafkaTemplate).send(eq("product-event"), argThat(e -> "UPDATE_PRODUCT".equals(e.getEventType())));
    }

    @Test
    @DisplayName("updateFood - Không tìm thấy ID ném PRODUCT_NOT_FOUND")
    void updateFood_notFound_throwsException() {
        FoodUpdateRequest updateRequest = new FoodUpdateRequest(
                "Burger", "A2", "20 mins", List.of("L"),
                List.of(BigDecimal.TEN), null, Type.FOOD, Set.of("Burger")
        );
        when(foodRepository.findById("bad-id")).thenReturn(Optional.empty());

        AppException ex = assertThrows(AppException.class,
                () -> foodService.updateFood("bad-id", updateRequest, sampleFile));
        assertEquals(ErrorCode.PRODUCT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    @DisplayName("getFoodById - Lấy chi tiết món ăn thành công")
    void getFoodById_success() {
        when(foodRepository.findById("food-001")).thenReturn(Optional.of(sampleFood));
        when(foodMapper.toFoodResponse(sampleFood)).thenReturn(sampleFoodResponse);

        FoodResponse result = foodService.getFoodById("food-001");
        assertEquals("food-001", result.id());
    }

    @Test
    @DisplayName("findFoodInfoById - Lấy thông tin rút gọn thành công")
    void findFoodInfoById_success() {
        when(foodRepository.findFoodInfoById("food-001"))
                .thenReturn(Optional.of(new FoodInfoResponse("food-001", "Cheese Burger")));

        FoodInfoResponse result = foodService.findFoodInfoById("food-001");
        assertEquals("Cheese Burger", result.name());
    }

    @Test
    @DisplayName("getFoodSnapshotById - Trả về ảnh đầu tiên hoặc null khi rỗng")
    void getFoodSnapshotById_success() {
        when(foodRepository.findById("food-001")).thenReturn(Optional.of(sampleFood));
        FoodSnapshotResponse snapshot = foodService.getFoodSnapshotById("food-001");
        assertEquals("http://localhost:8888/file/media/download/burger.jpg", snapshot.image());

        sampleFood.setImages(Collections.emptyList());
        FoodSnapshotResponse emptyImgSnapshot = foodService.getFoodSnapshotById("food-001");
        assertNull(emptyImgSnapshot.image());
    }

    @Test
    @DisplayName("findAllFood - Phân trang danh sách món ăn")
    void findAllFood_success() {
        Page<Food> page = new PageImpl<>(List.of(sampleFood));
        when(foodRepository.findAll(any(Pageable.class))).thenReturn(page);
        when(foodMapper.toFoodResponse(sampleFood)).thenReturn(sampleFoodResponse);

        PageResponse<FoodResponse> result = foodService.findAllFood(1, 5);
        assertEquals(1, result.getCurrentPage());
        assertEquals(1, result.getData().size());
    }

    @Test
    @DisplayName("deleteFoodById - Xóa món ăn, gọi PostClient và gửi Kafka DELETED")
    void deleteFoodById_success() {
        foodService.deleteFoodById("food-001");

        verify(foodRepository).deleteById("food-001");
        verify(postClient).deleteProduct("food-001");
        verify(kafkaTemplate).send(eq("product-event"), argThat(e -> "DELETED".equals(e.getEventType())));
    }
}

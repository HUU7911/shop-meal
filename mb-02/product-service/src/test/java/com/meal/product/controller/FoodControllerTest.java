
package com.meal.product.controller;

import com.meal.contract.common.ApiResponse;
import com.meal.contract.common.PageResponse;
import com.meal.product.dto.request.FoodRequest;
import com.meal.product.dto.request.FoodUpdateRequest;
import com.meal.product.dto.response.FoodInfoResponse;
import com.meal.product.dto.response.FoodResponse;
import com.meal.product.dto.response.FoodSnapshotResponse;
import com.meal.product.service.FoodService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FoodControllerTest {

    @Mock
    FoodService foodService;

    @InjectMocks
    FoodController foodController;

    FoodResponse foodResponse;
    FoodSnapshotResponse snapshotResponse;
    FoodInfoResponse infoResponse;

    @BeforeEach
    void setUp() {
        foodResponse = mock(FoodResponse.class);
        snapshotResponse = mock(FoodSnapshotResponse.class);
        infoResponse = mock(FoodInfoResponse.class);
    }

    // ==================== CREATE ====================

    @Test
    void create_WhenValidRequest_ShouldReturnApiResponse() {
        FoodRequest request = mock(FoodRequest.class);
        MultipartFile file = mock(MultipartFile.class);

        when(foodService.createFood(request, file)).thenReturn(foodResponse);

        ApiResponse<FoodResponse> result = foodController.create(request, file);

        assertThat(result).isNotNull();

        verify(foodService).createFood(request, file);
    }

    // ==================== FIND ALL ====================

    @Test
    void findAll_WhenCalled_ShouldReturnApiResponse() {
        int page = 1;
        int size = 5;

        @SuppressWarnings("unchecked")
        PageResponse<FoodResponse> pageResponse = mock(PageResponse.class);

        when(foodService.findAllFood(page, size)).thenReturn(pageResponse);

        ApiResponse<PageResponse<FoodResponse>> result =
                foodController.findAll(page, size);

        assertThat(result).isNotNull();

        verify(foodService).findAllFood(page, size);
    }

    @Test
    void findAll_WhenCustomPagination_ShouldPassCorrectParameters() {
        int page = 2;
        int size = 10;

        @SuppressWarnings("unchecked")
        PageResponse<FoodResponse> pageResponse = mock(PageResponse.class);

        when(foodService.findAllFood(page, size)).thenReturn(pageResponse);

        foodController.findAll(page, size);

        verify(foodService).findAllFood(2, 10);
    }

    // ==================== DELETE ====================

    @Test
    void delete_WhenCalled_ShouldDeleteFoodAndReturnApiResponse() {
        String id = "food-1";

        ApiResponse<Void> result = foodController.delete(id);

        assertThat(result).isNotNull();

        verify(foodService).deleteFoodById(id);
    }

    // ==================== FIND BY ID ====================

    @Test
    void findById_WhenFoodExists_ShouldReturnApiResponse() {
        String id = "food-1";

        when(foodService.getFoodById(id)).thenReturn(foodResponse);

        ApiResponse<FoodResponse> result = foodController.findById(id);

        assertThat(result).isNotNull();

        verify(foodService).getFoodById(id);
    }

    // ==================== FOOD SNAPSHOT ====================

    @Test
    void getFoodSnapshotById_WhenFoodExists_ShouldReturnApiResponse() {
        String id = "food-1";

        when(foodService.getFoodSnapshotById(id)).thenReturn(snapshotResponse);

        ApiResponse<FoodSnapshotResponse> result =
                foodController.getFoodSnapshotById(id);

        assertThat(result).isNotNull();

        verify(foodService).getFoodSnapshotById(id);
    }

    // ==================== FOOD INFO ====================

    @Test
    void getFoodInfoById_WhenFoodExists_ShouldReturnApiResponse() {
        String id = "food-1";

        when(foodService.findFoodInfoById(id)).thenReturn(infoResponse);

        ApiResponse<FoodInfoResponse> result = foodController.getFoodInfoById(id);

        assertThat(result).isNotNull();

        verify(foodService).findFoodInfoById(id);
    }

    // ==================== UPDATE ====================

    @Test
    void updateFood_WhenValidRequest_ShouldReturnApiResponse() {
        String id = "food-1";
        FoodUpdateRequest request = mock(FoodUpdateRequest.class);
        MultipartFile file = mock(MultipartFile.class);

        when(foodService.updateFood(id, request, file)).thenReturn(foodResponse);

        ApiResponse<FoodResponse> result =
                foodController.updateFood(id, request, file);

        assertThat(result).isNotNull();

        verify(foodService).updateFood(id, request, file);
    }

    @Test
    void updateFood_WhenFileIsNull_ShouldPassNullFileToService() {
        String id = "food-1";
        FoodUpdateRequest request = mock(FoodUpdateRequest.class);

        when(foodService.updateFood(id, request, null)).thenReturn(foodResponse);

        ApiResponse<FoodResponse> result =
                foodController.updateFood(id, request, null);

        assertThat(result).isNotNull();

        verify(foodService).updateFood(id, request, null);
    }
}

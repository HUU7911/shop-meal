package com.meal.product.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.meal.product.constant.Type;
import com.meal.product.dto.PageResponse;
import com.meal.product.dto.request.FoodRequest;
import com.meal.product.dto.request.FoodUpdateRequest;
import com.meal.product.dto.response.FoodInfoResponse;
import com.meal.product.dto.response.FoodResponse;
import com.meal.product.dto.response.FoodSnapshotResponse;
import com.meal.product.service.FoodService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
public class FoodControllerTest {

    MockMvc mockMvc;

    @Mock
    FoodService foodService;

    @InjectMocks
    FoodController foodController;

    ObjectMapper objectMapper = new ObjectMapper();
    FoodResponse sampleResponse;

    @BeforeEach
    void setUp() {
        objectMapper.findAndRegisterModules();
        mockMvc = MockMvcBuilders.standaloneSetup(foodController).build();

        sampleResponse = new FoodResponse(
                "food-001", "Pho Bo", "B1", "10 mins",
                "Traditional beef noodle soup",
                List.of("M", "L"),
                List.of(BigDecimal.valueOf(45000), BigDecimal.valueOf(55000)),
                List.of("http://localhost:8888/file/media/download/pho.jpg"),
                Type.FOOD, Set.of(), Instant.now()
        );
    }

    @Test
    @DisplayName("POST /food/create - Tạo món ăn với multipart/form-data")
    void create_endpoint_success() throws Exception {
        FoodRequest req = new FoodRequest(
                null, "Pho Bo", "B1", "10 mins", "Desc",
                List.of("M"), List.of(BigDecimal.valueOf(45000)),
                null, Type.FOOD, Set.of("Noodle"), null
        );

        MockMultipartFile foodPart = new MockMultipartFile(
                "food", "", MediaType.APPLICATION_JSON_VALUE, objectMapper.writeValueAsBytes(req)
        );
        MockMultipartFile filePart = new MockMultipartFile(
                "file", "pho.jpg", MediaType.IMAGE_JPEG_VALUE, "img-bytes".getBytes()
        );

        when(foodService.createFood(any(FoodRequest.class), any())).thenReturn(sampleResponse);

        mockMvc.perform(multipart("/food/create")
                        .file(foodPart)
                        .file(filePart))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.results.id").value("food-001"))
                .andExpect(jsonPath("$.results.name").value("Pho Bo"));
    }

    @Test
    @DisplayName("GET /food - Lấy danh sách phân trang")
    void findAll_endpoint_success() throws Exception {
        PageResponse<FoodResponse> pageResponse = PageResponse.<FoodResponse>builder()
                .currentPage(1)
                .pageSize(5)
                .totalPage(1)
                .totalElements(1)
                .data(List.of(sampleResponse))
                .build();

        when(foodService.findAllFood(1, 5)).thenReturn(pageResponse);

        mockMvc.perform(get("/food").param("page", "1").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.currentPage").value(1))
                .andExpect(jsonPath("$.results.data[0].name").value("Pho Bo"));
    }

    @Test
    @DisplayName("GET /food/{id} - Lấy chi tiết món ăn")
    void findById_endpoint_success() throws Exception {
        when(foodService.getFoodById("food-001")).thenReturn(sampleResponse);

        mockMvc.perform(get("/food/food-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.id").value("food-001"));
    }

    @Test
    @DisplayName("GET /food/snapshot/{id} - Lấy snapshot món ăn")
    void getSnapshot_endpoint_success() throws Exception {
        FoodSnapshotResponse snapshot = FoodSnapshotResponse.builder()
                .id("food-001").name("Pho Bo").image("pho.jpg")
                .size(List.of("M")).price(List.of(BigDecimal.valueOf(45000)))
                .build();

        when(foodService.getFoodSnapshotById("food-001")).thenReturn(snapshot);

        mockMvc.perform(get("/food/snapshot/food-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.image").value("pho.jpg"));
    }

    @Test
    @DisplayName("GET /food/info/{id} - Lấy thông tin tên món ăn")
    void getInfo_endpoint_success() throws Exception {
        when(foodService.findFoodInfoById("food-001"))
                .thenReturn(new FoodInfoResponse("food-001", "Pho Bo"));

        mockMvc.perform(get("/food/info/food-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.name").value("Pho Bo"));
    }

    @Test
    @DisplayName("PUT /food/update/{id} - Cập nhật món ăn")
    void update_endpoint_success() throws Exception {
        FoodUpdateRequest updateReq = new FoodUpdateRequest(
                "Pho Bo Dac Biet", "B1", "10 mins",
                List.of("L"), List.of(BigDecimal.valueOf(60000)),
                null, Type.FOOD, Set.of("Noodle")
        );

        MockMultipartFile foodPart = new MockMultipartFile(
                "food", "", MediaType.APPLICATION_JSON_VALUE, objectMapper.writeValueAsBytes(updateReq)
        );
        MockMultipartFile filePart = new MockMultipartFile(
                "file", "new-pho.jpg", MediaType.IMAGE_JPEG_VALUE, "img".getBytes()
        );

        when(foodService.updateFood(eq("food-001"), any(FoodUpdateRequest.class), any())).thenReturn(sampleResponse);

        mockMvc.perform(multipart(HttpMethod.PUT, "/food/update/food-001")
                        .file(foodPart)
                        .file(filePart))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.id").value("food-001"));
    }

    @Test
    @DisplayName("DELETE /food/delete/{id} - Xóa món ăn")
    void delete_endpoint_success() throws Exception {
        mockMvc.perform(delete("/food/delete/food-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Product deleted successfully"));

        verify(foodService).deleteFoodById("food-001");
    }
}

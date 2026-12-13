package com.meal.product.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.meal.product.dto.request.CategoryRequest;
import com.meal.product.dto.request.CategoryUpdateRequest;
import com.meal.product.dto.response.CategoryResponse;
import com.meal.product.service.CategoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
public class CategoryControllerTest {

    MockMvc mockMvc;

    @Mock
    CategoryService categoryService;

    @InjectMocks
    CategoryController categoryController;

    ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(categoryController).build();
    }

    @Test
    @DisplayName("POST /category/create - Tạo danh mục mới")
    void create_success() throws Exception {
        CategoryRequest req = new CategoryRequest("Pizza", "Italian pizza");
        when(categoryService.create(any())).thenReturn(new CategoryResponse("Pizza", "Italian pizza"));

        mockMvc.perform(post("/category/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.name").value("Pizza"));
    }

    @Test
    @DisplayName("GET /category - Lấy danh sách danh mục")
    void list_success() throws Exception {
        when(categoryService.findAll()).thenReturn(List.of(new CategoryResponse("Pizza", "Italian pizza")));

        mockMvc.perform(get("/category"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].name").value("Pizza"));
    }

    @Test
    @DisplayName("PUT /category/update/{name} - Cập nhật danh mục")
    void update_success() throws Exception {
        CategoryUpdateRequest req = new CategoryUpdateRequest("Pizza", "New desc");
        when(categoryService.update(eq("Pizza"), any())).thenReturn(new CategoryResponse("Pizza", "New desc"));

        mockMvc.perform(put("/category/update/Pizza")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.description").value("New desc"));
    }

    @Test
    @DisplayName("DELETE /category/delete/{name} - Xóa danh mục")
    void delete_success() throws Exception {
        mockMvc.perform(delete("/category/delete/Pizza"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Delete category successfully"));

        verify(categoryService).deleteById("Pizza");
    }
}

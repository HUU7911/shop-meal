
package com.meal.product.controller;

import com.meal.contract.common.ApiResponse;
import com.meal.product.dto.request.CategoryRequest;
import com.meal.product.dto.request.CategoryUpdateRequest;
import com.meal.product.dto.response.CategoryResponse;
import com.meal.product.service.CategoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryControllerTest {

    @Mock
    CategoryService categoryService;

    @InjectMocks
    CategoryController categoryController;

    CategoryResponse categoryResponse;

    @BeforeEach
    void setUp() {
        categoryResponse = mock(CategoryResponse.class);
    }

    // ==================== CREATE ====================

    @Test
    void create_WhenValidRequest_ShouldReturnApiResponse() {
        CategoryRequest request = mock(CategoryRequest.class);

        when(categoryService.create(request)).thenReturn(categoryResponse);

        ApiResponse<CategoryResponse> result = categoryController.create(request);

        assertThat(result).isNotNull();

        verify(categoryService).create(request);
    }

    // ==================== FIND ALL ====================

    @Test
    void list_WhenCategoriesExist_ShouldReturnApiResponse() {
        List<CategoryResponse> categories = List.of(
                categoryResponse,
                mock(CategoryResponse.class)
        );

        when(categoryService.findAll()).thenReturn(categories);

        ApiResponse<List<CategoryResponse>> result = categoryController.list();

        assertThat(result).isNotNull();

        verify(categoryService).findAll();
    }

    @Test
    void list_WhenNoCategories_ShouldReturnEmptyList() {
        when(categoryService.findAll()).thenReturn(List.of());

        ApiResponse<List<CategoryResponse>> result = categoryController.list();

        assertThat(result).isNotNull();

        verify(categoryService).findAll();
    }

    // ==================== UPDATE ====================

    @Test
    void updateCategory_WhenValidRequest_ShouldReturnApiResponse() {
        String name = "FOOD";
        CategoryUpdateRequest request = mock(CategoryUpdateRequest.class);

        when(categoryService.update(name, request)).thenReturn(categoryResponse);

        ApiResponse<CategoryResponse> result =
                categoryController.updateCategory(name, request);

        assertThat(result).isNotNull();

        verify(categoryService).update(name, request);
    }

    // ==================== DELETE ====================

    @Test
    void delete_WhenCalled_ShouldDeleteCategoryAndReturnApiResponse() {
        String name = "FOOD";

        ApiResponse<Void> result = categoryController.delete(name);

        assertThat(result).isNotNull();

        verify(categoryService).deleteById(name);
    }
}

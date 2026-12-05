
package com.meal.product.service;

import com.meal.product.dto.request.CategoryRequest;
import com.meal.product.dto.request.CategoryUpdateRequest;
import com.meal.product.dto.response.CategoryResponse;
import com.meal.product.entity.Category;
import com.meal.product.exception.AppException;
import com.meal.product.mapper.CategoryMapper;
import com.meal.product.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    CategoryRepository categoryRepository;

    @Mock
    CategoryMapper categoryMapper;

    @InjectMocks
    CategoryService categoryService;

    Category category;
    CategoryResponse categoryResponse;

    @BeforeEach
    void setUp() {
        category = mock(Category.class);
        categoryResponse = mock(CategoryResponse.class);
    }

    // ==================== CREATE ====================

    @Test
    void create_WhenValidRequest_ShouldReturnCategoryResponse() {
        CategoryRequest request = mock(CategoryRequest.class);

        when(categoryMapper.toCategory(request)).thenReturn(category);
        when(categoryRepository.save(category)).thenReturn(category);
        when(categoryMapper.toCategoryResponse(category)).thenReturn(categoryResponse);

        CategoryResponse result = categoryService.create(request);

        assertThat(result).isNotNull();
        assertThat(result).isEqualTo(categoryResponse);

        verify(categoryMapper).toCategory(request);
        verify(categoryRepository).save(category);
        verify(categoryMapper).toCategoryResponse(category);
    }

    // ==================== UPDATE ====================

    @Test
    void update_WhenCategoryExists_ShouldReturnUpdatedCategory() {
        String name = "FOOD";
        CategoryUpdateRequest request = mock(CategoryUpdateRequest.class);

        when(categoryRepository.findById(name)).thenReturn(Optional.of(category));
        when(categoryRepository.save(category)).thenReturn(category);
        when(categoryMapper.toCategoryResponse(category)).thenReturn(categoryResponse);

        CategoryResponse result = categoryService.update(name, request);

        assertThat(result).isNotNull();
        assertThat(result).isEqualTo(categoryResponse);

        verify(categoryRepository).findById(name);
        verify(categoryMapper).updateCategory(category, request);
        verify(categoryRepository).save(category);
        verify(categoryMapper).toCategoryResponse(category);
    }

    @Test
    void update_WhenCategoryNotFound_ShouldThrowAppException() {
        String name = "NOT_FOUND";
        CategoryUpdateRequest request = mock(CategoryUpdateRequest.class);

        when(categoryRepository.findById(name)).thenReturn(Optional.empty());

        assertThrows(AppException.class,
                () -> categoryService.update(name, request));

        verify(categoryRepository).findById(name);
        verify(categoryRepository, never()).save(any());
        verifyNoInteractions(categoryMapper);
    }

    // ==================== FIND ALL ====================

    @Test
    void findAll_WhenCategoriesExist_ShouldReturnCategoryList() {
        Category category1 = mock(Category.class);
        Category category2 = mock(Category.class);

        CategoryResponse response1 = mock(CategoryResponse.class);
        CategoryResponse response2 = mock(CategoryResponse.class);

        when(categoryRepository.findAll()).thenReturn(List.of(category1, category2));
        when(categoryMapper.toCategoryResponse(category1)).thenReturn(response1);
        when(categoryMapper.toCategoryResponse(category2)).thenReturn(response2);

        List<CategoryResponse> result = categoryService.findAll();

        assertThat(result).isNotNull();
        assertThat(result).hasSize(2);
        assertThat(result).containsExactly(response1, response2);

        verify(categoryRepository).findAll();
        verify(categoryMapper).toCategoryResponse(category1);
        verify(categoryMapper).toCategoryResponse(category2);
    }

    @Test
    void findAll_WhenNoCategories_ShouldReturnEmptyList() {
        when(categoryRepository.findAll()).thenReturn(List.of());

        List<CategoryResponse> result = categoryService.findAll();

        assertThat(result).isNotNull();
        assertThat(result).isEmpty();

        verify(categoryRepository).findAll();
        verifyNoInteractions(categoryMapper);
    }

    // ==================== DELETE ====================

    @Test
    void deleteById_WhenCalled_ShouldDeleteCategory() {
        String id = "FOOD";

        categoryService.deleteById(id);

        verify(categoryRepository).deleteById(id);
        verifyNoInteractions(categoryMapper);
    }
}

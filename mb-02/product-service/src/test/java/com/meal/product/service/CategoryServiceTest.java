package com.meal.product.service;

import com.meal.product.dto.request.CategoryRequest;
import com.meal.product.dto.request.CategoryUpdateRequest;
import com.meal.product.dto.response.CategoryResponse;
import com.meal.product.entity.Category;
import com.meal.product.exception.AppException;
import com.meal.product.exception.ErrorCode;
import com.meal.product.mapper.CategoryMapper;
import com.meal.product.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CategoryServiceTest {

    @Mock
    CategoryRepository categoryRepository;

    @Mock
    CategoryMapper categoryMapper;

    @InjectMocks
    CategoryService categoryService;

    private Category category;
    private CategoryResponse categoryResponse;

    @BeforeEach
    void setUp() {
        category = Category.builder()
                .name("Drink")
                .description("Beverages and soft drinks")
                .build();
        categoryResponse = new CategoryResponse("Drink", "Beverages and soft drinks");
    }

    @Test
    @DisplayName("create - Tạo mới danh mục thành công")
    void create_success() {
        CategoryRequest req = new CategoryRequest("Drink", "Beverages and soft drinks");
        when(categoryMapper.toCategory(req)).thenReturn(category);
        when(categoryRepository.save(category)).thenReturn(category);
        when(categoryMapper.toCategoryResponse(category)).thenReturn(categoryResponse);

        CategoryResponse res = categoryService.create(req);

        assertEquals("Drink", res.name());
        verify(categoryRepository).save(category);
    }

    @Test
    @DisplayName("update - Cập nhật danh mục thành công")
    void update_success() {
        CategoryUpdateRequest req = new CategoryUpdateRequest("Drink", "Updated description");
        when(categoryRepository.findById("Drink")).thenReturn(Optional.of(category));
        when(categoryRepository.save(category)).thenReturn(category);
        when(categoryMapper.toCategoryResponse(category)).thenReturn(new CategoryResponse("Drink", "Updated description"));

        CategoryResponse res = categoryService.update("Drink", req);

        verify(categoryMapper).updateCategory(category, req);
        assertEquals("Updated description", res.description());
    }

    @Test
    @DisplayName("update - Ném AppException(ACCESS_DENIED) khi danh mục không tồn tại")
    void update_notFound_throwsException() {
        CategoryUpdateRequest req = new CategoryUpdateRequest("Unknown", "Desc");
        when(categoryRepository.findById("Unknown")).thenReturn(Optional.empty());

        AppException ex = assertThrows(AppException.class, () -> categoryService.update("Unknown", req));
        assertEquals(ErrorCode.ACCESS_DENIED, ex.getErrorCode());
    }

    @Test
    @DisplayName("findAll - Trả về danh sách danh mục")
    void findAll_success() {
        when(categoryRepository.findAll()).thenReturn(List.of(category));
        when(categoryMapper.toCategoryResponse(category)).thenReturn(categoryResponse);

        List<CategoryResponse> result = categoryService.findAll();

        assertEquals(1, result.size());
        assertEquals("Drink", result.getFirst().name());
    }

    @Test
    @DisplayName("deleteById - Xóa danh mục theo ID")
    void deleteById_success() {
        categoryService.deleteById("Drink");
        verify(categoryRepository).deleteById("Drink");
    }
}

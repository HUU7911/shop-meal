package com.meal.product.mapper;

import com.meal.product.dto.request.CategoryRequest;
import com.meal.product.dto.request.CategoryUpdateRequest;
import com.meal.product.dto.response.CategoryResponse;
import com.meal.product.entity.Category;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.junit.jupiter.api.Assertions.*;

public class CategoryMapperTest {

    private final CategoryMapper categoryMapper = Mappers.getMapper(CategoryMapper.class);

    @Test
    @DisplayName("Map CategoryRequest -> Category -> CategoryResponse và updateCategory")
    void categoryMapping_success() {
        CategoryRequest req = new CategoryRequest("Dessert", "Sweet dishes");
        Category entity = categoryMapper.toCategory(req);

        assertEquals("Dessert", entity.getName());
        assertEquals("Sweet dishes", entity.getDescription());

        categoryMapper.updateCategory(entity, new CategoryUpdateRequest("Dessert", "Cakes & Ice Cream"));
        CategoryResponse res = categoryMapper.toCategoryResponse(entity);

        assertEquals("Cakes & Ice Cream", res.description());
    }
}

package com.meal.product.mapper;

import com.meal.product.constant.Type;
import com.meal.product.dto.request.FoodRequest;
import com.meal.product.dto.request.FoodUpdateRequest;
import com.meal.product.dto.response.FoodResponse;
import com.meal.product.entity.Category;
import com.meal.product.entity.Food;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class FoodMapperTest {

    private final FoodMapper foodMapper = Mappers.getMapper(FoodMapper.class);

    @Test
    @DisplayName("toFood - Map từ FoodRequest sang Food entity (bỏ qua categories)")
    void toFood_success() {
        FoodRequest request = new FoodRequest(
                "id-1", "Fried Chicken", "D1", "15 mins", "Crispy chicken",
                List.of("S", "L"), List.of(BigDecimal.valueOf(40000), BigDecimal.valueOf(75000)),
                List.of("chicken.jpg"), Type.FOOD, Set.of("Chicken"), Instant.now()
        );

        Food entity = foodMapper.toFood(request);

        assertNotNull(entity);
        assertEquals("Fried Chicken", entity.getName());
        assertEquals(Type.FOOD, entity.getType());
        assertNull(entity.getCategories());
    }

    @Test
    @DisplayName("toFoodResponse & updateFood - Map và cập nhật entity chính xác")
    void toFoodResponse_and_updateFood_success() {
        Food food = Food.builder()
                .id("id-1")
                .name("Old Name")
                .type(Type.FOOD)
                .categories(Set.of(Category.builder().name("FastFood").build()))
                .build();

        FoodUpdateRequest updateReq = new FoodUpdateRequest(
                "New Name", "D2", "10 mins",
                List.of("M"), List.of(BigDecimal.valueOf(50000)),
                List.of("new.jpg"), Type.DRINK, Set.of("Other")
        );

        foodMapper.updateFood(food, updateReq);
        assertEquals("New Name", food.getName());
        assertEquals(Type.DRINK, food.getType());
        assertEquals(1, food.getCategories().size());

        FoodResponse response = foodMapper.toFoodResponse(food);
        assertEquals("New Name", response.name());
        assertEquals("id-1", response.id());
    }
}

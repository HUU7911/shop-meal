package com.meal.product.repository;

import com.meal.product.constant.Type;
import com.meal.product.dto.response.FoodInfoResponse;
import com.meal.product.entity.Food;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
public class FoodRepositoryTest {

    @Autowired
    FoodRepository foodRepository;

    @Test
    @DisplayName("existsByName & findFoodInfoById - Truy vấn JPA hoạt động chính xác")
    void repositoryQueries_success() {
        Food saved = foodRepository.save(Food.builder()
                .name("Banh Mi")
                .position("C1")
                .timeWork("5 mins")
                .description("Crispy Vietnamese baguette")
                .size(List.of("Standard"))
                .price(List.of(BigDecimal.valueOf(25000)))
                .images(List.of("banhmi.jpg"))
                .type(Type.FOOD)
                .createdDate(Instant.now())
                .build());

        assertTrue(foodRepository.existsByName("Banh Mi"));
        assertFalse(foodRepository.existsByName("Unknown Food"));

        Optional<FoodInfoResponse> infoOpt = foodRepository.findFoodInfoById(saved.getId());
        assertTrue(infoOpt.isPresent());
        assertEquals("Banh Mi", infoOpt.get().name());
    }
}
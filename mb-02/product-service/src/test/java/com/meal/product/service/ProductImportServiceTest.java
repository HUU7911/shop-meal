package com.meal.product.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.meal.even.dto.ProductEvent;
import com.meal.product.entity.Category;
import com.meal.product.entity.Food;
import com.meal.product.repository.CategoryRepository;
import com.meal.product.repository.FoodRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProductImportServiceTest {

    @Mock
    FoodRepository foodRepository;

    @Mock
    CategoryRepository categoryRepository;

    @Mock
    KafkaTemplate<String, ProductEvent> kafkaTemplate;

    ProductImportService productImportService;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        productImportService = new ProductImportService(
                foodRepository,
                categoryRepository,
                objectMapper,
                kafkaTemplate
        );
    }

    @Test
    @DisplayName("importCategories - Đọc categories.json và lưu danh mục mới")
    void importCategories_success() {
        when(categoryRepository.existsById(anyString())).thenReturn(false);
        when(categoryRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        assertDoesNotThrow(() -> productImportService.importCategories());
        verify(categoryRepository).saveAll(anyList());
    }

    @Test
    @DisplayName("importFoods - Đọc products.json, lưu DB và publish event Kafka")
    void importFoods_success() {
        when(categoryRepository.findById(anyString()))
                .thenAnswer(inv -> Optional.of(Category.builder().name(inv.getArgument(0)).build()));

        when(foodRepository.saveAll(anyList())).thenAnswer(inv -> {
            List<Food> foods = inv.getArgument(0);
            for (int i = 0; i < foods.size(); i++) {
                foods.get(i).setId("imported-id-" + i);
            }
            return foods;
        });

        when(kafkaTemplate.send(eq("product-event"), anyString(), any(ProductEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        assertDoesNotThrow(() -> productImportService.importFoods());
        verify(foodRepository).saveAll(anyList());
    }
}
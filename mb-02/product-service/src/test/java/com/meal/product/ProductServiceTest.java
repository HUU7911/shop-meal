package com.meal.product;

import com.meal.product.configuration.CustomJwtDecodeTest;
import com.meal.product.controller.CategoryControllerTest;
import com.meal.product.controller.FoodControllerTest;
import com.meal.product.exception.GlobalExceptionHandlerTest;
import com.meal.product.mapper.CategoryMapperTest;
import com.meal.product.mapper.FoodMapperTest;
import com.meal.product.repository.FoodRepositoryTest;
import com.meal.product.service.CategoryServiceTest;
import com.meal.product.service.FoodServiceTest;
import com.meal.product.service.ProductImportServiceTest;
import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;
import org.junit.platform.suite.api.SuiteDisplayName;

@Suite
@SuiteDisplayName("Product Service Full Test Suite")
@SelectClasses({
        FoodServiceTest.class,
        CategoryServiceTest.class,
        ProductImportServiceTest.class,
        FoodControllerTest.class,
        CategoryControllerTest.class,
        FoodRepositoryTest.class,
        FoodMapperTest.class,
        CategoryMapperTest.class,
        GlobalExceptionHandlerTest.class,
        CustomJwtDecodeTest.class
})
public class ProductServiceTest {
    // Chạy class này (ProductServiceTest) để thực thi toàn bộ unit test của tất cả các package trong product-service
}

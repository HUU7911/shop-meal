package com.meal.product.dto.request;

import com.meal.contract.constant.Type;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

public record FoodUpdateRequest(
        String name,
        String position,
        String timeWork,
        List<String> size,
        List<BigDecimal> price,
        List<MultipartFile> images,
        Type type,
        Set<String> categories
) {}

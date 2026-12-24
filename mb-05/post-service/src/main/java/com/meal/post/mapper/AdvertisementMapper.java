package com.meal.post.mapper;

import com.meal.post.dto.response.AdvertisementResponse;
import com.meal.post.entity.Advertisement;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AdvertisementMapper {
    AdvertisementResponse toAdvertisementResponse(Advertisement advertisement);
}

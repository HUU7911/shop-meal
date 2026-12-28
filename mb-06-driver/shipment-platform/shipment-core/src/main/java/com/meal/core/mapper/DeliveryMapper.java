package com.meal.core.mapper;

import com.meal.core.dto.request.CreateDeliveryRequest;
import com.meal.core.dto.response.DeliveryResponse;
import com.meal.core.entity.Delivery;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DeliveryMapper {

    Delivery toEntity(CreateDeliveryRequest request);

    DeliveryResponse toResponse(Delivery delivery);

    // Ẩn thông tin khách khi shipper chưa nhận đơn
    @Mapping(target = "receiverName", ignore = true)
    @Mapping(target = "phone", ignore = true)
    @Mapping(target = "driverId", ignore = true)
    DeliveryResponse toMaskedResponse(Delivery delivery);
}
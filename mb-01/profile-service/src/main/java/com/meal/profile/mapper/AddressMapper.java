package com.meal.profile.mapper;

import com.meal.profile.dto.request.AddressRequest;
import com.meal.profile.dto.request.AddressUpdateRequest;
import com.meal.profile.dto.response.AddressResponse;
import com.meal.profile.entity.Address;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface AddressMapper {

    Address toAddress(AddressRequest request);

    AddressResponse toAddressResponse(Address address);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "profile", ignore = true)
    void updateAddress(@MappingTarget Address address, AddressUpdateRequest request);
}

package com.meal.profile.mapper;

import com.meal.profile.dto.request.ProfileCreationRequest;
import com.meal.profile.dto.request.ProfileUpdateRequest;
import com.meal.profile.dto.response.ProfileResponse;
import com.meal.profile.entity.Profile;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface ProfileMapper {

    @Mapping(target = "addresses", ignore = true)
    Profile toProfile(ProfileCreationRequest request);

    @Mapping(target = "addresses")
    ProfileResponse toProfileResponse(Profile profile);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "userId", ignore = true)
    @Mapping(target = "addresses", ignore = true)
    @Mapping(target = "avatar", ignore = true)
    void updateProfile(@MappingTarget Profile profile, ProfileUpdateRequest request);

}

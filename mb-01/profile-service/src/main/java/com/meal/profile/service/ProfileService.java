package com.meal.profile.service;

import lombok.experimental.NonFinal;
import org.springframework.transaction.annotation.Transactional;
import com.meal.profile.dto.request.ProfileCreationRequest;
import com.meal.profile.dto.request.ProfileUpdateRequest;
import com.meal.profile.dto.response.ProfileResponse;
import com.meal.profile.entity.Profile;
import com.meal.profile.exception.AppException;
import com.meal.profile.exception.ErrorCode;
import com.meal.profile.mapper.ProfileMapper;
import com.meal.profile.repository.ProfileRepository;
import com.meal.profile.repository.httpclient.FileClient;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ProfileService {

    ProfileMapper profileMapper;
    ProfileRepository profileRepository;
    FileClient fileClient;

    @NonFinal
    final String CURRENT_USER =
            "T(org.springframework.security.core.context.SecurityContextHolder).context.authentication.name";

    public ProfileResponse createProfile(ProfileCreationRequest request) {
        Profile profile = profileMapper.toProfile(request);

        return profileMapper.toProfileResponse(profileRepository.save(profile));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<ProfileResponse> getAllProfile() {
        return profileRepository.findAll().stream()
                .map(profileMapper::toProfileResponse).toList();
    }

    public ProfileResponse getProfile(String id) {
        var response = profileRepository.findByUserId(id).orElseThrow(
                () -> new AppException(ErrorCode.USER_NOT_FOUND)
        );

        return profileMapper.toProfileResponse(response);
    }

    @Cacheable(cacheNames = "profile", key = CURRENT_USER)
    public ProfileResponse getMyProfile() {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();

        Profile profile = profileRepository.findByUserId(userId).orElseThrow(
                () -> new AppException(ErrorCode.USER_NOT_FOUND)
        );

        return profileMapper.toProfileResponse(profile);
    }

    @CacheEvict(cacheNames = "profile", key = CURRENT_USER)
    public ProfileResponse updateProfile(ProfileUpdateRequest request) {
        var userId = SecurityContextHolder.getContext().getAuthentication().getName();

        var profile = profileRepository.findByUserId(userId).orElseThrow(
                () -> new AppException(ErrorCode.USER_NOT_FOUND)
        );

        profileMapper.updateProfile(profile, request);

        return profileMapper.toProfileResponse(profileRepository.save(profile));
    }

    @CacheEvict(cacheNames = "profile", key = CURRENT_USER)
    public ProfileResponse uploadAvatar(MultipartFile file) throws IOException {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();

        var profile = profileRepository.findByUserId(userId).orElseThrow(
                () -> new AppException(ErrorCode.USER_NOT_FOUND)
        );

        var avatar = fileClient.uploadMedia(file);

        profile.setAvatar(avatar.getResults().getUrl());

        return profileMapper.toProfileResponse(profileRepository.save(profile));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    @CacheEvict(cacheNames = "profile", key = "#p0")
    public void deleteProfile(String userId) {
        profileRepository.deleteByUserId(userId);
    }
}

package com.meal.profile.service;

import com.meal.profile.dto.request.AddressRequest;
import com.meal.profile.dto.request.AddressUpdateRequest;
import com.meal.profile.dto.response.AddressResponse;
import com.meal.profile.exception.AppException;
import com.meal.profile.exception.ErrorCode;
import com.meal.profile.mapper.AddressMapper;
import com.meal.profile.repository.AddressRepository;
import com.meal.profile.repository.ProfileRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AddressService {

    AddressMapper addressMapper;
    AddressRepository addressRepository;
    ProfileRepository profileRepository;

    @Transactional
    public AddressResponse createAddress(AddressRequest request) {
        var userId = SecurityContextHolder.getContext().getAuthentication().getName();
        var profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new AppException(ErrorCode.PROFILE_NOT_FOUND));
        if (addressRepository.existsByProfile_IdAndAddressDetail(
                profile.getId(), request.getAddressDetail())) {
            throw new AppException(ErrorCode.ADDRESS_EXISTED);
        }
        var address = addressMapper.toAddress(request);
        address.setProfile(profile);
        address = addressRepository.save(address);
        return addressMapper.toAddressResponse(address);
    }

    @Transactional
    public AddressResponse updateAddress(String addressId, AddressUpdateRequest request) {
        var userId = SecurityContextHolder.getContext().getAuthentication().getName();
        var address = addressRepository.findByIdAndProfile_UserId(addressId, userId)
                .orElseThrow(() -> new AppException(ErrorCode.ADDRESS_NOT_FOUND));
        addressMapper.updateAddress(address, request);
        return addressMapper.toAddressResponse(addressRepository.save(address));
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> getAllAddress() {
        var userId = SecurityContextHolder.getContext().getAuthentication().getName();
        return addressRepository.findAllByProfile_UserId(userId)
                .stream()
                .map(addressMapper::toAddressResponse)
                .toList();
    }

    @Transactional
    public void deleteAddress(String addressId) {
        var userId = SecurityContextHolder.getContext().getAuthentication().getName();
        var address = addressRepository
                .findByIdAndProfile_UserId(addressId, userId)
                .orElseThrow(() -> new AppException(ErrorCode.ADDRESS_NOT_FOUND));

        addressRepository.delete(address);
    }
}
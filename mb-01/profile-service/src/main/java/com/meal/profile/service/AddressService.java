package com.meal.profile.service;

import com.meal.profile.dto.request.AddressRequest;
import com.meal.profile.dto.request.AddressUpdateRequest;
import com.meal.profile.dto.response.AddressResponse;
import com.meal.profile.exception.AppException;
import com.meal.profile.exception.ErrorCode;
import com.meal.profile.mapper.AddressMapper;
import com.meal.profile.repository.AddressRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AddressService {

    AddressMapper addressMapper;
    AddressRepository addressRepository;

    public AddressResponse createAddress(AddressRequest request) {
        if (addressRepository.existsByAddressDetail(request.getAddressDetail())) {
            throw new AppException(ErrorCode.ADDRESS_EXISTED);
        }

        var userId = SecurityContextHolder.getContext().getAuthentication().getName();
        var address = addressMapper.toAddress(request);
        address.setUserId(userId);

        address = addressRepository.save(address);
        return addressMapper.toAddressResponse(address);
    }

    public AddressResponse updateAddress(AddressUpdateRequest request) {
        var userId = SecurityContextHolder.getContext().getAuthentication().getName();
        var address = addressRepository.findByUserId(userId).orElseThrow(() -> new AppException(ErrorCode.ADDRESS_NOT_FOUND));
        addressMapper.updateAddress(address, request);
        return addressMapper.toAddressResponse(address);
    }

    public List<AddressResponse> getAllAddress() {
        return addressRepository.findAll().stream().map(addressMapper::toAddressResponse).toList();
    }

    public void deleteAddress() {
        var userId = SecurityContextHolder.getContext().getAuthentication().getName();
        addressRepository.deleteByUserId(userId);
    }
}

package com.meal.profile.repository;

import com.meal.profile.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AddressRepository extends JpaRepository<Address, String> {

    boolean existsByProfile_IdAndAddressDetail(String profileId, String addressDetail);

    Optional<Address> findByIdAndProfile_UserId(String id, String userId);

    List<Address> findAllByProfile_UserId(String userId);

    void deleteByIdAndProfile_UserId(String id, String userId);

    void deleteAllByProfile_UserId(String userId);
}

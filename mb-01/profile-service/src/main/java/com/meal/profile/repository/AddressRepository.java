package com.meal.profile.repository;

import com.meal.profile.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AddressRepository extends JpaRepository<Address, String> {
    boolean existsByAddressDetail(String addressDetail);

    Optional<Address> findByUserId(String userId);
    void deleteByUserId(String userId);
}

package com.meal.shipment.repository;

import com.meal.contract.constant.DeliveryStatus;
import com.meal.shipment.entity.Delivery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;

public interface ShipmentRepository extends JpaRepository<Delivery, Long> {
    boolean existsByOrderId(String orderId);
    boolean existsByDriverIdAndStatusIn(String driverId, Collection<DeliveryStatus> statuses);
    Optional<Delivery> findByIdAndDriverId(Long id, String driverId);
    Page<Delivery> findByStatus(DeliveryStatus status, Pageable pageable);
    Page<Delivery> findByDriverId(String driverId, Pageable pageable);
    Optional<Delivery> findByOrderId(String orderId);
}
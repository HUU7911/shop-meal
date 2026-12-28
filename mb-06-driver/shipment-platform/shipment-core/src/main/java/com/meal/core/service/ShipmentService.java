package com.meal.core.service;

import com.meal.contract.common.PageResponse;
import com.meal.contract.constant.DeliveryStatus;
import com.meal.contract.event.DeliveryStatusChangedEvent;
import com.meal.contract.excetion.AppException;
import com.meal.contract.excetion.ErrorCode;
import com.meal.core.dto.request.CreateDeliveryRequest;
import com.meal.core.dto.response.DeliveryResponse;
import com.meal.core.entity.Delivery;
import com.meal.core.mapper.DeliveryMapper;
import com.meal.core.repository.ShipmentRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ShipmentService {

    @NonFinal
    private static final List<DeliveryStatus> ACTIVE = List.of(DeliveryStatus.ASSIGNED, DeliveryStatus.PICKED_UP);

    @NonFinal
    private static final int MAX_PAGE_SIZE = 50;

    ShipmentRepository repository;
    DeliveryMapper mapper;
    ApplicationEventPublisher events;

    @Transactional
    public DeliveryResponse create(CreateDeliveryRequest request) {
        if (repository.existsByOrderId(request.orderId()))
            throw new AppException(ErrorCode.DELIVERY_EXISTED);

        Delivery delivery = mapper.toEntity(request);
        delivery.moveTo(DeliveryStatus.SEARCHING);
        return mapper.toResponse(repository.save(delivery));
    }

    public PageResponse<DeliveryResponse> byStatus(DeliveryStatus status, int page, int size) {
        var data = repository.findByStatus(status, pageable(page, size, Sort.Direction.ASC));
        return toPage(data, mapper::toResponse);
    }

    public PageResponse<DeliveryResponse> available(int page, int size) {
        var data = repository.findByStatus(DeliveryStatus.SEARCHING, pageable(page, size, Sort.Direction.ASC));
        return toPage(data, mapper::toMaskedResponse);
    }

    public PageResponse<DeliveryResponse> mine(int page, int size) {
        var data = repository.findByDriverId(SecurityContextHolder.getContext().getAuthentication().getName(),
                pageable(page, size, Sort.Direction.DESC));
        return toPage(data, mapper::toResponse);
    }

    @Transactional
    public DeliveryResponse accept(Long id) {
        String driverId = SecurityContextHolder.getContext().getAuthentication().getName();
        if (repository.existsByDriverIdAndStatusIn(driverId, ACTIVE))
            throw new AppException(ErrorCode.DRIVER_BUSY);

        Delivery delivery = repository.findById(id).orElseThrow(() -> new AppException(ErrorCode.DELIVERY_NOT_FOUND));
        delivery.assign(driverId);
        return mapper.toResponse(delivery);
    }

    @Transactional
    public DeliveryResponse updateMine(Long id, DeliveryStatus next) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        Delivery delivery = repository.findByIdAndDriverId(id, userId)
                .orElseThrow(() -> new AppException(ErrorCode.DELIVERY_NOT_FOUND));
        delivery.moveTo(next);
        events.publishEvent(new DeliveryStatusChangedEvent(delivery.getOrderId(), next));
        return mapper.toResponse(delivery);
    }

    @Transactional
    public DeliveryResponse cancel(Long id) {
        Delivery delivery = repository.findById(id).orElseThrow(() -> new AppException(ErrorCode.DELIVERY_NOT_FOUND));
        delivery.moveTo(DeliveryStatus.CANCELLED);
        return mapper.toResponse(delivery);
    }

    private Pageable pageable(int page, int size, Sort.Direction direction) {
        return PageRequest.of(Math.max(page, 1) - 1,
                Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(direction, "createdAt"));
    }

    private PageResponse<DeliveryResponse> toPage(Page<Delivery> data, Function<Delivery, DeliveryResponse> map) {
        return PageResponse.<DeliveryResponse>builder()
                .currentPage(data.getNumber() + 1)
                .pageSize(data.getSize())
                .totalPage(data.getTotalPages())
                .totalElements(data.getTotalElements())
                .data(data.getContent().stream().map(map).toList())
                .build();
    }
}
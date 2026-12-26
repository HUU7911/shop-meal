package com.meal.shipment.entity;

import com.meal.contract.constant.DeliveryStatus;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "deliveries", indexes = {
        @Index(name = "idx_delivery_status_created", columnList = "status, createdAt"),
        @Index(name = "idx_delivery_driver_created", columnList = "driverId, createdAt")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Delivery {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(unique = true, nullable = false)
    String orderId;

    @Column(nullable = false, length = 20)
    String orderCode;

    @Column(nullable = false, length = 100)
    String receiverName;

    @Column(nullable = false, length = 20)
    String phone;

    @Column(nullable = false, length = 500)
    String address;

    @Column(nullable = false, precision = 19, scale = 2)
    BigDecimal codAmount; // tiền shipper phải thu, 0 nếu đã trả online

    String driverId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    DeliveryStatus status = DeliveryStatus.PENDING;

    Instant createdAt;
    Instant updatedAt;

    @Version
    Long version; // chống hai shipper cùng nhận một đơn

    public Delivery(String orderId, String orderCode, String receiverName,
                    String phone, String address, BigDecimal codAmount) {
        this.orderId = orderId;
        this.orderCode = orderCode;
        this.receiverName = receiverName;
        this.phone = phone;
        this.address = address;
        this.codAmount = codAmount;
    }

    public void moveTo(DeliveryStatus next) {
        if (!status.canMoveTo(next))
            throw new IllegalStateException(status + " -> " + next);
        status = next;
        if (next == DeliveryStatus.SEARCHING) driverId = null;
    }

    public void assign(String driverId) {
        moveTo(DeliveryStatus.ASSIGNED);
        this.driverId = driverId;
    }

    @PrePersist
    void onCreate() {
        createdAt = updatedAt = Instant.now();
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
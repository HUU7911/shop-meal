package com.meal.shipment.entity;

import com.meal.contract.constant.DeliveryStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

@Entity
@Table(name = "deliveries")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Delivery {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(unique = true, nullable = false)
    String orderId;

    String driverId;

    @Enumerated(EnumType.STRING)
    DeliveryStatus status = DeliveryStatus.PENDING;

    @Version
    Long version; // chống hai request cùng cập nhật một đơn

    public void moveTo(DeliveryStatus next) {
        if (!status.canMoveTo(next))
            throw new IllegalStateException(status + " -> " + next);
        status = next;
    }

    public void assign(String driverId) {
        moveTo(DeliveryStatus.ASSIGNED);
        this.driverId = driverId;
    }
}

package com.meal.contract.constant;

public enum DeliveryStatus {
    PENDING, SEARCHING, ASSIGNED, PICKED_UP, DELIVERED, CANCELLED, FAILED;

    public boolean canMoveTo(DeliveryStatus next) {
        return switch (this) {
            case PENDING   -> next == SEARCHING || next == CANCELLED;
            case SEARCHING -> next == ASSIGNED || next == CANCELLED;
            case ASSIGNED  -> next == PICKED_UP || next == SEARCHING || next == CANCELLED;
            case PICKED_UP -> next == DELIVERED || next == FAILED;
            default        -> false;
        };
    }
}

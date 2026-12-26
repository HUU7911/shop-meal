package com.meal.shipment.service;

import com.meal.shipment.dto.response.Location;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class DriverLocationService {

    private static final String PREFIX = "driver:location:";
    private final StringRedisTemplate redis;

    public void save(String driverId, Location location) {
        // Tự xóa sau 60 giây nếu shipper ngừng gửi
        redis.opsForValue().set(PREFIX + driverId,
                location.lat() + "," + location.lng(), Duration.ofSeconds(60));
    }

    public Location find(String driverId) {
        String value = redis.opsForValue().get(PREFIX + driverId);
        if (value == null) return null;
        String[] parts = value.split(",");
        return new Location(Double.valueOf(parts[0]), Double.valueOf(parts[1]));
    }
}
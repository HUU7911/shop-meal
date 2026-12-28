package com.meal.tracking.service;

import com.meal.contract.dto.Location;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class DriverLocationService {

    @NonFinal
    static final String PREFIX = "driver:location:";

    StringRedisTemplate redis;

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
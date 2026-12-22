package com.meal.notification.mapper;

import com.meal.notification.dto.response.NotificationResponse;
import com.meal.notification.entity.Notification;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface NotificationMapper {
    NotificationResponse toNotificationResponse(Notification notification);
}

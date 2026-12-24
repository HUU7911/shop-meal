package com.meal.post.entity;

import lombok.*;
import lombok.experimental.FieldDefaults;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.MongoId;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "advertisement")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Advertisement {

    @MongoId
    String id;

    String userId;

    String url;

    Date createdAt;

    Date modifiedAt;
}

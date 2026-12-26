package com.meal.profile.dto.response;

import com.meal.profile.entity.Address;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDate;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProfileResponse {

    String id;

    String userId;

    String username;

    String firstName;

    String lastName;

    String phoneNumber;

    String email;

    Set<Address> addresses;

    String avatar;

    LocalDate dob;
}

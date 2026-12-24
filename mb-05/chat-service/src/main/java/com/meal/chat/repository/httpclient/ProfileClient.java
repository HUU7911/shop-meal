package com.meal.chat.repository.httpclient;

import com.meal.chat.configuration.AuthenticationRequestInterceptor;
import com.meal.contract.common.ApiResponse;
import com.meal.contract.dto.ProfileResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(
        name = "profile-service",
        configuration = {AuthenticationRequestInterceptor.class}
)
public interface ProfileClient {
    @GetMapping("/profile/my-profile")
    ApiResponse<ProfileResponse> getMyProfile();
}
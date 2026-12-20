package com.meal.profile.repository.httpclient;

import com.meal.contract.common.ApiResponse;
import com.meal.profile.configuration.AuthenticationRequestInterceptor;
import com.meal.profile.dto.response.FileResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@FeignClient(
        name = "file-service",
        configuration = {AuthenticationRequestInterceptor.class}
)
public interface FileClient {
    @PostMapping(value = "/file/media/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ApiResponse<FileResponse> uploadMedia(@RequestPart("file") MultipartFile file) throws IOException;

    @PostMapping(value = "/file/media/{fileId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ApiResponse<Void> deleteMedia(@PathVariable("fileId") String fileId);
}

package com.meal.file.controller;

import com.meal.file.dto.response.FileData;
import com.meal.file.dto.response.FileResponse;
import com.meal.file.exception.AppException;
import com.meal.file.exception.ErrorCode;
import com.meal.file.exception.GlobalExceptionHandler;
import com.meal.file.service.FileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
public class FileControllerTest {

    private MockMvc mockMvc;

    @Mock
    private FileService fileService;

    @InjectMocks
    private FileController fileController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(fileController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("POST /media/upload - Upload file thành công")
    void uploadMedia_success() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "pizza.png",
                MediaType.IMAGE_PNG_VALUE,
                "png-data".getBytes(StandardCharsets.UTF_8)
        );
        FileResponse response = FileResponse.builder()
                .originalFileName("pizza.png")
                .url("http://localhost:8888/api/v1/file/media/download/abc.png")
                .build();

        when(fileService.uploadFile(any())).thenReturn(response);

        mockMvc.perform(multipart("/media/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.results.originalFileName").value("pizza.png"))
                .andExpect(jsonPath("$.results.url").value("http://localhost:8888/api/v1/file/media/download/abc.png"));
    }

    @Test
    @DisplayName("GET /media/download/{fileId} - Tải file thành công")
    void downloadMedia_success() throws Exception {
        byte[] content = "binary-content".getBytes(StandardCharsets.UTF_8);
        FileData fileData = new FileData(MediaType.IMAGE_PNG_VALUE, new ByteArrayInputStream(content));

        when(fileService.download("abc.png")).thenReturn(fileData);

        mockMvc.perform(get("/media/download/abc.png"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG_VALUE))
                .andExpect(content().bytes(content));
    }

    @Test
    @DisplayName("GET /media/download/{fileId} - Trả về lỗi khi không tìm thấy file")
    void downloadMedia_notFound() throws Exception {
        when(fileService.download("not-exist.png")).thenThrow(new AppException(ErrorCode.FILE_NOT_FOUND));

        mockMvc.perform(get("/media/download/not-exist.png"))
                .andExpect(jsonPath("$.code").value(ErrorCode.FILE_NOT_FOUND.getCode()));
    }
}

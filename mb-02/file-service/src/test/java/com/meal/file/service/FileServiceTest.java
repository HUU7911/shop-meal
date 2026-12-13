package com.meal.file.service;

import com.meal.file.dto.FileInfo;
import com.meal.file.dto.response.FileData;
import com.meal.file.dto.response.FileResponse;
import com.meal.file.entity.FileMgmt;
import com.meal.file.exception.AppException;
import com.meal.file.exception.ErrorCode;
import com.meal.file.mapper.FileMgmtMapper;
import com.meal.file.repository.FileMgmtRepository;
import com.meal.file.repository.FileRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class FileServiceTest {

    @Mock
    private FileRepository fileRepository;

    @Mock
    private FileMgmtRepository fileMgmtRepository;

    @Mock
    private FileMgmtMapper fileMgmtMapper;

    @InjectMocks
    private FileService fileService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("user-99", null, List.of())
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("uploadFile - Lưu MinIO, gắn ownerId từ SecurityContext và lưu MongoDB")
    void uploadFile_success() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "combo.jpg",
                "image/jpeg",
                "img-bytes".getBytes(StandardCharsets.UTF_8)
        );

        FileInfo fileInfo = FileInfo.builder()
                .name("generated-id.jpg")
                .contentType("image/jpeg")
                .size(9L)
                .md5Checksum("hash")
                .path("products/generated-id.jpg")
                .url("http://localhost:8888/api/v1/file/media/download/generated-id.jpg")
                .build();

        FileMgmt mapped = FileMgmt.builder()
                .id("generated-id.jpg")
                .contentType("image/jpeg")
                .path("products/generated-id.jpg")
                .build();

        when(fileRepository.store(file)).thenReturn(fileInfo);
        when(fileMgmtMapper.toFileMgmt(fileInfo)).thenReturn(mapped);
        when(fileMgmtRepository.save(any(FileMgmt.class))).thenAnswer(inv -> inv.getArgument(0));

        FileResponse response = fileService.uploadFile(file);

        assertNotNull(response);
        assertEquals("combo.jpg", response.getOriginalFileName());
        assertEquals("http://localhost:8888/api/v1/file/media/download/generated-id.jpg", response.getUrl());
        assertEquals("user-99", mapped.getOwnerId());
        verify(fileMgmtRepository).save(mapped);
    }

    @Test
    @DisplayName("download - Trả về FileData khi tìm thấy metadata trong DB")
    void download_success() throws Exception {
        FileMgmt fileMgmt = FileMgmt.builder()
                .id("file-1")
                .contentType("image/png")
                .path("products/file-1.png")
                .build();
        InputStream stream = new ByteArrayInputStream("content".getBytes(StandardCharsets.UTF_8));

        when(fileMgmtRepository.findById("file-1")).thenReturn(Optional.of(fileMgmt));
        when(fileRepository.read("products/file-1.png")).thenReturn(stream);

        FileData data = fileService.download("file-1");

        assertNotNull(data);
        assertEquals("image/png", data.contentType());
        assertSame(stream, data.resource());
    }

    @Test
    @DisplayName("download - Ném AppException FILE_NOT_FOUND khi fileId không tồn tại")
    void download_notFound_throwsAppException() {
        when(fileMgmtRepository.findById("missing-id")).thenReturn(Optional.empty());

        AppException ex = assertThrows(AppException.class, () -> fileService.download("missing-id"));
        assertEquals(ErrorCode.FILE_NOT_FOUND, ex.getErrorCode());
        verifyNoInteractions(fileRepository);
    }
}

package com.meal.file.repository;

import com.meal.file.dto.FileInfo;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.MinioClient;
import io.minio.ObjectWriteResponse;
import io.minio.PutObjectArgs;
import okhttp3.Headers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.util.DigestUtils;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class FileRepositoryTest {

    @Mock
    private MinioClient minioClient;

    private FileRepository fileRepository;

    @BeforeEach
    void setUp() {
        fileRepository = new FileRepository(minioClient);
        ReflectionTestUtils.setField(fileRepository, "bucket", "products-bucket");
        ReflectionTestUtils.setField(fileRepository, "urlPrefix", "http://localhost:8888/api/v1/file/media/download/");
    }

    @Test
    @DisplayName("store - Upload file lên MinIO và trả về FileInfo đầy đủ")
    void store_success() throws Exception {
        byte[] content = "hello image bytes".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile multipartFile = new MockMultipartFile(
                "file",
                "burger.png",
                "image/png",
                content
        );
        when(minioClient.putObject(any(PutObjectArgs.class))).thenReturn(mock(ObjectWriteResponse.class));

        FileInfo result = fileRepository.store(multipartFile);

        assertNotNull(result);
        assertNotNull(result.getName());
        assertTrue(result.getName().endsWith(".png"));
        assertEquals(content.length, result.getSize());
        assertEquals("image/png", result.getContentType());
        assertEquals(DigestUtils.md5DigestAsHex(content), result.getMd5Checksum());
        assertEquals("products/" + result.getName(), result.getPath());
        assertEquals("http://localhost:8888/api/v1/file/media/download/" + result.getName(), result.getUrl());

        ArgumentCaptor<PutObjectArgs> captor = ArgumentCaptor.forClass(PutObjectArgs.class);
        verify(minioClient).putObject(captor.capture());
        assertEquals("products-bucket", captor.getValue().bucket());
        assertEquals("products/" + result.getName(), captor.getValue().object());
    }

    @Test
    @DisplayName("read - Đọc InputStream từ MinIO theo objectKey")
    void read_success() throws Exception {
        byte[] data = "file-stream".getBytes(StandardCharsets.UTF_8);
        GetObjectResponse mockResponse = new GetObjectResponse(
                Headers.of(),
                "products-bucket",
                null,
                "products/test.png",
                new ByteArrayInputStream(data)
        );
        when(minioClient.getObject(any(GetObjectArgs.class))).thenReturn(mockResponse);

        try (InputStream is = fileRepository.read("products/test.png")) {
            assertArrayEquals(data, is.readAllBytes());
        }

        verify(minioClient).getObject(any(GetObjectArgs.class));
    }
}

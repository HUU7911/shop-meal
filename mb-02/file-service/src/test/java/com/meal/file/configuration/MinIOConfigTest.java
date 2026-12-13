package com.meal.file.configuration;

import io.minio.MinioClient;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertNotNull;

public class MinIOConfigTest {

    @Test
    @DisplayName("minioClient - Khởi tạo MinioClient bean thành công")
    void minioClient_createsInstance() {
        MinIOConfig config = new MinIOConfig();
        ReflectionTestUtils.setField(config, "endpoint", "http://localhost:9000");
        ReflectionTestUtils.setField(config, "accessKey", "minioadmin");
        ReflectionTestUtils.setField(config, "secretKey", "minioadmin");

        MinioClient client = config.minioClient();

        assertNotNull(client);
    }
}

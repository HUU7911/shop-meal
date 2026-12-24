package com.meal.file.repository;

import com.meal.file.dto.FileInfo;
import com.meal.file.exception.AppException;
import com.meal.file.exception.ErrorCode;
import com.meal.file.service.ImageConverter;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import lombok.RequiredArgsConstructor;
import org.apache.tika.Tika;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import org.springframework.util.DigestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class FileRepository {

    private static final Set<String> SUPPORTED_IMAGE_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif", "image/bmp"
    );

    private final MinioClient minioClient;
    private final ImageConverter imageConverter;

    @Value("${minio.config.bucket}")
    private String bucket;

    @Value("${app.file.download-prefix}")
    private String urlPrefix;

    public FileInfo store(MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File must not be empty");
        }

        String mimeType = detectMimeType(file);
        if (!SUPPORTED_IMAGE_TYPES.contains(mimeType)) {
            throw new AppException(ErrorCode.INVALID_FILE);
        }

        boolean isGif = "image/gif".equals(mimeType);
        String fileName = UUID.randomUUID() + (isGif ? ".gif" : ".webp");
        String objectKey = "products/" + fileName;
        String contentType = isGif ? mimeType : "image/webp";
        byte[] fileBytes;

        if (isGif) {
            fileBytes = file.getBytes();
        } else {
            try (InputStream input = file.getInputStream()) {
                fileBytes = imageConverter.convertToWebP(input);
            }
        }

        String md5Checksum = DigestUtils.md5DigestAsHex(fileBytes);

        try (InputStream input = new ByteArrayInputStream(fileBytes)) {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .stream(input, (long) fileBytes.length, (long) -1)
                    .contentType(contentType)
                    .build());
        }

        return FileInfo.builder()
                .name(fileName)
                .size(fileBytes.length)
                .contentType(contentType)
                .md5Checksum(md5Checksum)
                .path(objectKey)
                .url(urlPrefix + fileName)
                .build();
    }

    public InputStream read(String objectKey) throws Exception {
        return minioClient.getObject(GetObjectArgs.builder()
                .bucket(bucket)
                .object(objectKey)
                .build());
    }

    public void remove(String objectKey) throws Exception {
        minioClient.removeObject(RemoveObjectArgs.builder()
                .bucket(bucket)
                .object(objectKey)
                .build());
    }

    private String detectMimeType(MultipartFile file) throws IOException {
        try (InputStream input = file.getInputStream()) {
            return new Tika().detect(input);
        }
    }
}
package com.meal.file.mapper;

import com.meal.file.dto.FileInfo;
import com.meal.file.entity.FileMgmt;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.junit.jupiter.api.Assertions.*;

public class FileMgmtMapperTest {

    private final FileMgmtMapper mapper = Mappers.getMapper(FileMgmtMapper.class);

    @Test
    @DisplayName("toFileMgmt - Map FileInfo sang FileMgmt và ánh xạ name sang id")
    void toFileMgmt_success() {
        FileInfo fileInfo = FileInfo.builder()
                .name("uuid-image.png")
                .ownerId("user-1")
                .contentType("image/png")
                .size(2048L)
                .md5Checksum("abc123")
                .path("products/uuid-image.png")
                .url("http://localhost:8888/api/v1/file/media/download/uuid-image.png")
                .build();

        FileMgmt entity = mapper.toFileMgmt(fileInfo);

        assertNotNull(entity);
        assertEquals("uuid-image.png", entity.getId());
        assertEquals("user-1", entity.getOwnerId());
        assertEquals("image/png", entity.getContentType());
        assertEquals(2048L, entity.getSize());
        assertEquals("abc123", entity.getMd5Checksum());
        assertEquals("products/uuid-image.png", entity.getPath());
    }

    @Test
    @DisplayName("toFileMgmt - Trả về null khi input null")
    void toFileMgmt_nullInput_returnsNull() {
        assertNull(mapper.toFileMgmt(null));
    }
}

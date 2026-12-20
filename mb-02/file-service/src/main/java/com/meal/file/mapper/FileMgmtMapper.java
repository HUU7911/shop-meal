package com.meal.file.mapper;

import com.meal.file.dto.FileInfo;
import com.meal.file.entity.FileMgmt;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface FileMgmtMapper {

    FileMgmt toFileMgmt(FileInfo fileInfo);
}

package com.meal.file;

import com.meal.file.configuration.CustomJwtDecodeTest;
import com.meal.file.configuration.JwtAuthenticationEntrypointTest;
import com.meal.file.configuration.MinIOConfigTest;
import com.meal.file.controller.FileControllerTest;
import com.meal.file.exception.GlobalExceptionHandlerTest;
import com.meal.file.mapper.FileMgmtMapperTest;
import com.meal.file.repository.FileRepositoryTest;
import com.meal.file.service.FileServiceTest;
import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;
import org.junit.platform.suite.api.SuiteDisplayName;

@Suite
@SuiteDisplayName("File Service Full Test Suite")
@SelectClasses({
        CustomJwtDecodeTest.class,
        JwtAuthenticationEntrypointTest.class,
        MinIOConfigTest.class,
        FileMgmtMapperTest.class,
        FileRepositoryTest.class,
        FileServiceTest.class,
        FileControllerTest.class,
        GlobalExceptionHandlerTest.class
})
public class FileServiceTestSuite {
}

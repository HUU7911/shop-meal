package com.meal.identity.service;

import com.meal.identity.dto.request.PermissionRequest;
import com.meal.identity.dto.response.PermissionResponse;
import com.meal.identity.entity.Permission;
import com.meal.identity.mapper.PermissionMapper;
import com.meal.identity.repository.PermissionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PermissionServiceTest {
    @Mock PermissionMapper permissionMapper;
    @Mock PermissionRepository permissionRepository;
    @InjectMocks PermissionService permissionService;

    @Test
    void create_ShouldMapSaveAndReturnResponse() {
        PermissionRequest request = PermissionRequest.builder().name("READ_PRODUCT").description("Read products").build();
        Permission permission = Permission.builder().name("READ_PRODUCT").description("Read products").build();
        PermissionResponse expected = PermissionResponse.builder().name("READ_PRODUCT").description("Read products").build();
        when(permissionMapper.toPermission(request)).thenReturn(permission);
        when(permissionRepository.save(permission)).thenReturn(permission);
        when(permissionMapper.toPermissionResponse(permission)).thenReturn(expected);

        assertSame(expected, permissionService.create(request));
        verify(permissionRepository).save(permission);
    }

    @Test
    void getAll_ShouldMapAllPermissions() {
        Permission first = Permission.builder().name("READ").build();
        Permission second = Permission.builder().name("WRITE").build();
        PermissionResponse firstResponse = PermissionResponse.builder().name("READ").build();
        PermissionResponse secondResponse = PermissionResponse.builder().name("WRITE").build();
        when(permissionRepository.findAll()).thenReturn(List.of(first, second));
        when(permissionMapper.toPermissionResponse(first)).thenReturn(firstResponse);
        when(permissionMapper.toPermissionResponse(second)).thenReturn(secondResponse);

        assertEquals(List.of(firstResponse, secondResponse), permissionService.getAll());
    }

    @Test
    void getAll_WhenEmpty_ShouldReturnEmptyList() {
        when(permissionRepository.findAll()).thenReturn(List.of());
        assertTrue(permissionService.getAll().isEmpty());
        verifyNoInteractions(permissionMapper);
    }

    @Test
    void deleteById_ShouldDeletePermission() {
        permissionService.deleteById("READ");
        verify(permissionRepository).deleteById("READ");
    }
}

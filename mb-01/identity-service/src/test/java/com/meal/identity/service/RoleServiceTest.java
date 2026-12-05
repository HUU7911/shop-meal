package com.meal.identity.service;

import com.meal.identity.dto.request.RoleRequest;
import com.meal.identity.dto.request.RoleUpdateRequest;
import com.meal.identity.dto.response.RoleResponse;
import com.meal.identity.entity.Permission;
import com.meal.identity.entity.Role;
import com.meal.identity.exception.AppException;
import com.meal.identity.mapper.RoleMapper;
import com.meal.identity.repository.PermissionRepository;
import com.meal.identity.repository.RoleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoleServiceTest {
    @Mock RoleMapper roleMapper;
    @Mock RoleRepository roleRepository;
    @Mock PermissionRepository permissionRepository;
    @InjectMocks RoleService roleService;

    @Test
    void create_ShouldSaveRoleWithPermissions() {
        RoleRequest request = RoleRequest.builder().name("ADMIN").permissions(Set.of("READ", "WRITE")).build();
        Role role = Role.builder().name("ADMIN").build();
        List<Permission> permissions = List.of(Permission.builder().name("READ").build(), Permission.builder().name("WRITE").build());
        RoleResponse expected = RoleResponse.builder().name("ADMIN").build();
        when(roleMapper.toRole(request)).thenReturn(role);
        when(permissionRepository.findAllById(request.getPermissions())).thenReturn(permissions);
        when(roleRepository.save(role)).thenReturn(role);
        when(roleMapper.toRoleResponse(role)).thenReturn(expected);

        assertSame(expected, roleService.create(request));
        assertEquals(2, role.getPermissions().size());
        verify(roleRepository).save(role);
    }

    @Test
    void create_WithNoPermissions_ShouldSaveEmptySet() {
        RoleRequest request = RoleRequest.builder().name("USER").permissions(Set.of()).build();
        Role role = Role.builder().name("USER").build();
        when(roleMapper.toRole(request)).thenReturn(role);
        when(permissionRepository.findAllById(request.getPermissions())).thenReturn(List.of());
        when(roleRepository.save(role)).thenReturn(role);
        when(roleMapper.toRoleResponse(role)).thenReturn(RoleResponse.builder().name("USER").build());

        assertNotNull(roleService.create(request));
        assertTrue(role.getPermissions().isEmpty());
    }

    @Test
    void getAll_ShouldMapEveryRole() {
        Role first = Role.builder().name("USER").build();
        Role second = Role.builder().name("ADMIN").build();
        RoleResponse firstResponse = RoleResponse.builder().name("USER").build();
        RoleResponse secondResponse = RoleResponse.builder().name("ADMIN").build();
        when(roleRepository.findAll()).thenReturn(List.of(first, second));
        when(roleMapper.toRoleResponse(first)).thenReturn(firstResponse);
        when(roleMapper.toRoleResponse(second)).thenReturn(secondResponse);

        assertEquals(List.of(firstResponse, secondResponse), roleService.getAll());
    }

    @Test
    void getAll_WhenEmpty_ShouldReturnEmptyList() {
        when(roleRepository.findAll()).thenReturn(List.of());
        assertTrue(roleService.getAll().isEmpty());
        verifyNoInteractions(roleMapper);
    }

    @Test
    void updateRole_ShouldReplacePermissionsAndUpdateFields() {
        Role role = Role.builder().name("USER").build();
        RoleUpdateRequest request = RoleUpdateRequest.builder().description("Updated").permissions(Set.of("READ")).build();
        Permission permission = Permission.builder().name("READ").build();
        RoleResponse expected = RoleResponse.builder().name("USER").build();
        when(roleRepository.findById("USER")).thenReturn(Optional.of(role));
        when(permissionRepository.findAllById(request.getPermissions())).thenReturn(List.of(permission));
        when(roleRepository.save(role)).thenReturn(role);
        when(roleMapper.toRoleResponse(role)).thenReturn(expected);

        assertSame(expected, roleService.updateRole("USER", request));
        assertTrue(role.getPermissions().contains(permission));
        verify(roleMapper).updateRole(role, request);
        verify(roleRepository).save(role);
    }

    @Test
    void updateRole_WhenRoleDoesNotExist_ShouldThrow() {
        RoleUpdateRequest request = RoleUpdateRequest.builder().permissions(Set.of()).build();
        when(roleRepository.findById("MISSING")).thenReturn(Optional.empty());

        assertThrows(AppException.class, () -> roleService.updateRole("MISSING", request));
        verifyNoInteractions(permissionRepository);
        verify(roleRepository, never()).save(any());
    }

    @Test
    void deleteById_ShouldDeleteRole() {
        roleService.deleteById("USER");
        verify(roleRepository).deleteById("USER");
    }
}

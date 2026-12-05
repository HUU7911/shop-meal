
package com.meal.identity.controller;

import com.meal.identity.dto.request.RoleRequest;
import com.meal.identity.dto.request.RoleUpdateRequest;
import com.meal.identity.dto.response.RoleResponse;
import com.meal.identity.service.RoleService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoleControllerTest {

    @Mock
    RoleService roleService;

    @InjectMocks
    RoleController controller;

    @Test
    void create_ShouldReturnRoleResponse() throws Exception {
        RoleRequest request = mock(RoleRequest.class);
        RoleResponse expected = mock(RoleResponse.class);

        when(roleService.create(request)).thenReturn(expected);

        var response = controller.create(request);

        assertSame(expected, response.getResults());
        verify(roleService).create(request);
    }

    @Test
    void getAll_ShouldReturnRoleList() {
        List<RoleResponse> expected = List.of(
                mock(RoleResponse.class),
                mock(RoleResponse.class)
        );

        when(roleService.getAll()).thenReturn(expected);

        var response = controller.getAll();

        assertSame(expected, response.getResults());
        assertEquals(2, response.getResults().size());
        verify(roleService).getAll();
    }

    @Test
    void delete_ShouldReturnSuccessMessage() throws Exception {
        String roleName = "ADMIN";

        var response = controller.delete(roleName);

        assertEquals("role deleted successfully", response.getMessage());
        verify(roleService).deleteById(roleName);
    }

    @Test
    void update_ShouldReturnUpdatedRoleResponse() throws Exception {
        String roleName = "ADMIN";
        RoleUpdateRequest request = mock(RoleUpdateRequest.class);
        RoleResponse expected = mock(RoleResponse.class);

        when(roleService.updateRole(roleName, request)).thenReturn(expected);

        var response = controller.update(roleName, request);

        assertSame(expected, response.getResults());
        verify(roleService).updateRole(roleName, request);
    }
}

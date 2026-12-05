
package com.meal.identity.controller;

import com.meal.identity.dto.request.PermissionRequest;
import com.meal.identity.dto.response.PermissionResponse;
import com.meal.identity.service.PermissionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PermissionControllerTest {

    @Mock
    PermissionService permissionService;

    @InjectMocks
    PermissionController controller;

    @Test
    void create_ShouldReturnPermissionResponse() {
        PermissionRequest request = mock(PermissionRequest.class);
        PermissionResponse expected = mock(PermissionResponse.class);

        when(permissionService.create(request)).thenReturn(expected);

        var response = controller.create(request);

        assertSame(expected, response.getResults());
        verify(permissionService).create(request);
    }

    @Test
    void getAll_ShouldReturnPermissionList() {
        List<PermissionResponse> expected = List.of(
                mock(PermissionResponse.class),
                mock(PermissionResponse.class)
        );

        when(permissionService.getAll()).thenReturn(expected);

        var response = controller.getAll();

        assertSame(expected, response.getResults());
        assertEquals(2, response.getResults().size());
        verify(permissionService).getAll();
    }

    @Test
    void delete_ShouldReturnSuccessMessage() {
        String permissionId = "READ_PRODUCT";

        var response = controller.delete(permissionId);

        assertEquals("permission deleted successfully", response.getMessage());
        verify(permissionService).deleteById(permissionId);
    }
}

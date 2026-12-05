
package com.meal.identity.controller;

import com.meal.contract.common.PageResponse;
import com.meal.identity.dto.request.UserCreationRequest;
import com.meal.identity.dto.request.UserUpdateRequest;
import com.meal.identity.dto.response.UserResponse;
import com.meal.identity.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    UserService userService;

    @InjectMocks
    UserController controller;

    @Test
    void createUser_ShouldReturnUserResponse() {
        UserCreationRequest request = mock(UserCreationRequest.class);
        UserResponse expected = mock(UserResponse.class);

        when(userService.createUser(request)).thenReturn(expected);

        var response = controller.createUser(request);

        assertSame(expected, response.getResults());
        verify(userService).createUser(request);
    }

    @Test
    void getUser_ShouldReturnUserResponse() {
        String userId = "user-01";
        UserResponse expected = mock(UserResponse.class);

        when(userService.getUserById(userId)).thenReturn(expected);

        var response = controller.getUser(userId);

        assertSame(expected, response.getResults());
        verify(userService).getUserById(userId);
    }

    @Test
    void updateUser_ShouldReturnUpdatedUserResponse() {
        String userId = "user-01";
        UserUpdateRequest request = mock(UserUpdateRequest.class);
        UserResponse expected = mock(UserResponse.class);

        when(userService.updateUser(userId, request)).thenReturn(expected);

        var response = controller.updateUser(userId, request);

        assertSame(expected, response.getResults());
        verify(userService).updateUser(userId, request);
    }

    @Test
    void updateMySelf_ShouldReturnUpdatedUserResponse() {
        UserUpdateRequest request = mock(UserUpdateRequest.class);
        UserResponse expected = mock(UserResponse.class);

        when(userService.updateMySelf(request)).thenReturn(expected);

        var response = controller.updateMySelf(request);

        assertSame(expected, response.getResults());
        verify(userService).updateMySelf(request);
    }

    @Test
    void getAllUsers_ShouldReturnPageResponse() {
        int page = 2;
        int size = 5;
        PageResponse<UserResponse> expected = mock(PageResponse.class);

        when(userService.getAllUsers(page, size)).thenReturn(expected);

        var response = controller.getAllUsers(page, size);

        assertSame(expected, response.getResults());
        verify(userService).getAllUsers(page, size);
    }

    @Test
    void getAllUsers_WithDefaultParameters_ShouldUseDefaultValues() {
        PageResponse<UserResponse> expected = mock(PageResponse.class);

        when(userService.getAllUsers(10, 10)).thenReturn(expected);

        var response = controller.getAllUsers(10, 10);

        assertSame(expected, response.getResults());
        verify(userService).getAllUsers(10, 10);
    }

    @Test
    void getMyInfor_ShouldReturnUserResponse() {
        UserResponse expected = mock(UserResponse.class);

        when(userService.getMyInfor()).thenReturn(expected);

        var response = controller.getMyInfor();

        assertSame(expected, response.getResults());
        verify(userService).getMyInfor();
    }

    @Test
    void deleteUser_ShouldReturnSuccessMessage() {
        String userId = "user-01";

        var response = controller.deleteUser(userId);

        assertEquals("user has been deleted", response.getMessage());
        verify(userService).deleteUser(userId);
    }
}

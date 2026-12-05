
package com.meal.identity.service;

import com.meal.contract.common.PageResponse;
import com.meal.contract.constant.RoleDefine;
import com.meal.contract.event.NotificationEvent;
import com.meal.identity.dto.request.ProfileCreationRequest;
import com.meal.identity.dto.request.UserCreationRequest;
import com.meal.identity.dto.request.UserUpdateRequest;
import com.meal.identity.dto.response.UserResponse;
import com.meal.identity.entity.Role;
import com.meal.identity.entity.User;
import com.meal.identity.exception.AppException;
import com.meal.identity.exception.ErrorCode;
import com.meal.identity.mapper.ProfileMapper;
import com.meal.identity.mapper.UserMapper;
import com.meal.identity.repository.RoleRepository;
import com.meal.identity.repository.UserRepository;
import com.meal.identity.repository.httpclient.ProfileClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    UserMapper userMapper;

    @Mock
    UserRepository userRepository;

    @Mock
    PasswordEncoder passwordEncoder;

    @Mock
    RoleRepository roleRepository;

    @Mock
    ProfileClient profileClient;

    @Mock
    ProfileMapper profileMapper;

    @Mock
    KafkaTemplate<String, NotificationEvent> kafkaTemplate;

    @InjectMocks
    UserService userService;

    private User user;
    private Role role;
    private UserResponse userResponse;
    private ProfileCreationRequest profileRequest;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .id("user-01")
                .username("huumod")
                .email("huu@gmail.com")
                .password("123456")
                .build();

        role = mock(Role.class);
        userResponse = mock(UserResponse.class);
        profileRequest = mock(ProfileCreationRequest.class);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // ==================== CREATE USER ====================

    @Test
    void createUser_WithExistingEmail_ShouldThrowException() {
        UserCreationRequest request = mock(UserCreationRequest.class);

        when(request.getEmail()).thenReturn("huu@gmail.com");
        when(userRepository.existsByEmail("huu@gmail.com"))
                .thenReturn(true);

        assertThrows(
                AppException.class,
                () -> userService.createUser(request)
        );

        verify(userRepository, never()).save(any());
        verifyNoInteractions(kafkaTemplate, profileClient);
    }

    @Test
    void createUser_Success_ShouldCreateUserAndSendNotification() {
        UserCreationRequest request = mock(UserCreationRequest.class);

        when(request.getEmail()).thenReturn("huu@gmail.com");
        when(userRepository.existsByEmail("huu@gmail.com"))
                .thenReturn(false);

        when(userMapper.toUser(request)).thenReturn(user);
        when(passwordEncoder.encode("123456"))
                .thenReturn("encoded-password");

        when(roleRepository.findById(RoleDefine.USER.name()))
                .thenReturn(Optional.of(role));

        when(userRepository.save(user)).thenReturn(user);
        when(profileMapper.toProfileCreationRequest(request))
                .thenReturn(profileRequest);

        when(userMapper.toResponse(user)).thenReturn(userResponse);

        UserResponse response = userService.createUser(request);

        assertSame(userResponse, response);
        assertEquals("encoded-password", user.getPassword());
        assertTrue(user.getRoles().contains(role));

        verify(userRepository).save(user);
        verify(profileClient).create(profileRequest);
        verify(profileRequest).setUserId("user-01");
        verify(profileRequest).setDob(user.getBirthday());

        verify(kafkaTemplate).send(
                eq("create-user"),
                any(NotificationEvent.class)
        );

        verify(userMapper).toResponse(user);
    }

    @Test
    void createUser_WhenRoleNotFound_ShouldCreateUserWithoutRole() {
        UserCreationRequest request = mock(UserCreationRequest.class);

        when(request.getEmail()).thenReturn("huu@gmail.com");
        when(userRepository.existsByEmail(anyString()))
                .thenReturn(false);

        when(userMapper.toUser(request)).thenReturn(user);
        when(passwordEncoder.encode("123456"))
                .thenReturn("encoded-password");

        when(roleRepository.findById(RoleDefine.USER.name()))
                .thenReturn(Optional.empty());

        when(userRepository.save(user)).thenReturn(user);
        when(profileMapper.toProfileCreationRequest(request))
                .thenReturn(profileRequest);

        when(userMapper.toResponse(user)).thenReturn(userResponse);

        UserResponse response = userService.createUser(request);

        assertSame(userResponse, response);
        assertTrue(user.getRoles().isEmpty());

        verify(kafkaTemplate).send(
                eq("create-user"),
                any(NotificationEvent.class)
        );
    }

    @Test
    void createUser_WhenRepositorySaveFails_ShouldThrowUserExist() {
        UserCreationRequest request = mock(UserCreationRequest.class);

        when(request.getEmail()).thenReturn("huu@gmail.com");
        when(userRepository.existsByEmail(anyString()))
                .thenReturn(false);

        when(userMapper.toUser(request)).thenReturn(user);
        when(passwordEncoder.encode(anyString()))
                .thenReturn("encoded-password");

        when(roleRepository.findById(RoleDefine.USER.name()))
                .thenReturn(Optional.empty());

        when(userRepository.save(user))
                .thenThrow(new RuntimeException("Database error"));

        assertThrows(
                AppException.class,
                () -> userService.createUser(request)
        );

        verifyNoInteractions(profileClient, kafkaTemplate);
    }

    @Test
    void createUser_WhenKafkaFails_ShouldThrowUserNotCreated() {
        UserCreationRequest request = mock(UserCreationRequest.class);

        when(request.getEmail()).thenReturn("huu@gmail.com");
        when(userRepository.existsByEmail(anyString()))
                .thenReturn(false);

        when(userMapper.toUser(request)).thenReturn(user);
        when(passwordEncoder.encode(anyString()))
                .thenReturn("encoded-password");

        when(roleRepository.findById(RoleDefine.USER.name()))
                .thenReturn(Optional.empty());

        when(userRepository.save(user)).thenReturn(user);
        when(profileMapper.toProfileCreationRequest(request))
                .thenReturn(profileRequest);

        doThrow(new RuntimeException("Kafka unavailable"))
                .when(kafkaTemplate)
                .send(eq("create-user"), any(NotificationEvent.class));

        AppException exception = assertThrows(
                AppException.class,
                () -> userService.createUser(request)
        );

        assertEquals(ErrorCode.USER_NOT_CREATED, exception.getErrorCode());

        verify(profileClient).create(profileRequest);
        verify(userRepository).save(user);
        verify(userMapper, never()).toResponse(any());
    }

    // ==================== INTERNAL CREATE USER ====================

    @Test
    void internalCreateUser_WithExistingEmail_ShouldThrowException() {
        UserCreationRequest request = mock(UserCreationRequest.class);

        when(request.getEmail()).thenReturn("huu@gmail.com");
        when(userRepository.existsByEmail(anyString()))
                .thenReturn(true);

        assertThrows(
                AppException.class,
                () -> userService.internalCreateUser(request)
        );

        verify(userRepository, never()).save(any());
        verifyNoInteractions(kafkaTemplate, profileClient);
    }

    @Test
    void internalCreateUser_Success_ShouldCreateStaff() {
        UserCreationRequest request = mock(UserCreationRequest.class);

        when(request.getEmail()).thenReturn("staff@gmail.com");
        when(userRepository.existsByEmail(anyString()))
                .thenReturn(false);

        when(userMapper.toUser(request)).thenReturn(user);
        when(passwordEncoder.encode(anyString()))
                .thenReturn("encoded-password");

        when(roleRepository.findById(RoleDefine.STAFF.name()))
                .thenReturn(Optional.of(role));

        when(userRepository.save(user)).thenReturn(user);
        when(profileMapper.toProfileCreationRequest(request))
                .thenReturn(profileRequest);

        when(userMapper.toResponse(user)).thenReturn(userResponse);

        UserResponse response = userService.internalCreateUser(request);

        assertSame(userResponse, response);
        assertTrue(user.getRoles().contains(role));

        verify(roleRepository).findById(RoleDefine.STAFF.name());
        verify(profileClient).create(profileRequest);

        verify(kafkaTemplate).send(
                eq("internal-create-staff"),
                any(NotificationEvent.class)
        );
    }

    @Test
    void internalCreateUser_WhenKafkaFails_ShouldThrowException() {
        UserCreationRequest request = mock(UserCreationRequest.class);

        when(request.getEmail()).thenReturn("staff@gmail.com");
        when(userRepository.existsByEmail(anyString()))
                .thenReturn(false);

        when(userMapper.toUser(request)).thenReturn(user);
        when(passwordEncoder.encode(anyString()))
                .thenReturn("encoded-password");

        when(roleRepository.findById(RoleDefine.STAFF.name()))
                .thenReturn(Optional.empty());

        when(userRepository.save(user)).thenReturn(user);
        when(profileMapper.toProfileCreationRequest(request))
                .thenReturn(profileRequest);

        doThrow(new RuntimeException("Kafka unavailable"))
                .when(kafkaTemplate)
                .send(eq("internal-create-staff"), any(NotificationEvent.class));

        AppException exception = assertThrows(
                AppException.class,
                () -> userService.internalCreateUser(request)
        );

        assertEquals(ErrorCode.USER_NOT_CREATED, exception.getErrorCode());

        verify(profileClient).create(profileRequest);
    }

    // ==================== GET ALL USERS ====================

    @Test
    void getAllUsers_ShouldReturnPageResponse() {
        User user2 = User.builder()
                .id("user-02")
                .username("user2")
                .email("user2@gmail.com")
                .build();

        List<User> users = List.of(user, user2);

        Page<User> page = new PageImpl<>(users,
                org.springframework.data.domain.PageRequest.of(0, 10),
                25);

        when(userRepository.findAll(any(Pageable.class)))
                .thenReturn(page);

        when(userMapper.toResponse(any(User.class)))
                .thenReturn(userResponse);

        PageResponse<UserResponse> response =
                userService.getAllUsers(1, 10);

        assertNotNull(response);
        assertEquals(1, response.getCurrentPage());
        assertEquals(10, response.getPageSize());
        assertEquals(3, response.getTotalPage());
        assertEquals(25, response.getTotalElements());
        assertEquals(2, response.getData().size());

        ArgumentCaptor<Pageable> captor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(userRepository).findAll(captor.capture());

        assertEquals(0, captor.getValue().getPageNumber());
        assertEquals(10, captor.getValue().getPageSize());
        assertEquals(
                "createdAt",
                captor.getValue().getSort().getOrderFor("createdAt").getProperty()
        );
    }

    @Test
    void getAllUsers_WithEmptyData_ShouldReturnEmptyPage() {
        Page<User> page = Page.empty(
                org.springframework.data.domain.PageRequest.of(0, 10)
        );

        when(userRepository.findAll(any(Pageable.class)))
                .thenReturn(page);

        PageResponse<UserResponse> response =
                userService.getAllUsers(1, 10);

        assertNotNull(response);
        assertTrue(response.getData().isEmpty());
        assertEquals(0, response.getTotalElements());

        verify(userMapper, never()).toResponse(any());
    }

    // ==================== UPDATE USER ====================

    @Test
    void updateUser_WithNonExistingUser_ShouldThrowException() {
        UserUpdateRequest request = mock(UserUpdateRequest.class);

        when(userRepository.findById("unknown"))
                .thenReturn(Optional.empty());

        assertThrows(
                RuntimeException.class,
                () -> userService.updateUser("unknown", request)
        );

        verify(userRepository, never()).save(any());
    }

    @Test
    void updateUser_Success_ShouldUpdatePasswordAndRoles() {
        UserUpdateRequest request = mock(UserUpdateRequest.class);

        when(userRepository.findById("user-01"))
                .thenReturn(Optional.of(user));

        when(request.getPassword()).thenReturn("new-password");
        when(request.getRoles()).thenReturn(Set.of("ADMIN"));

        when(passwordEncoder.encode("new-password"))
                .thenReturn("encoded-new-password");

        when(roleRepository.findAllById(Set.of("ADMIN")))
                .thenReturn(List.of(role));

        when(userRepository.save(user)).thenReturn(user);
        when(userMapper.toResponse(user)).thenReturn(userResponse);

        UserResponse response =
                userService.updateUser("user-01", request);

        assertSame(userResponse, response);
        assertEquals("encoded-new-password", user.getPassword());
        assertTrue(user.getRoles().contains(role));

        verify(userMapper).updateUser(request, user);
        verify(userRepository).save(user);
        verify(roleRepository).findAllById(Set.of("ADMIN"));
    }

    @Test
    void updateUser_WithNullRoles_ShouldKeepExistingRoles() {
        UserUpdateRequest request = mock(UserUpdateRequest.class);

        when(userRepository.findById("user-01"))
                .thenReturn(Optional.of(user));

        when(request.getPassword()).thenReturn(null);
        when(request.getRoles()).thenReturn(null);

        when(userRepository.save(user)).thenReturn(user);
        when(userMapper.toResponse(user)).thenReturn(userResponse);

        UserResponse response =
                userService.updateUser("user-01", request);

        assertSame(userResponse, response);

        verify(roleRepository, never()).findAllById(any());
        verify(userRepository).save(user);
    }

    // ==================== UPDATE MYSELF ====================

    @Test
    void updateMySelf_Success_ShouldUpdateCurrentUser() {
        UserUpdateRequest request = mock(UserUpdateRequest.class);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "user-01", null
                )
        );

        when(userRepository.findById("user-01"))
                .thenReturn(Optional.of(user));

        when(request.getPassword()).thenReturn("new-password");
        when(passwordEncoder.encode("new-password"))
                .thenReturn("encoded-new-password");

        when(userRepository.save(user)).thenReturn(user);
        when(userMapper.toResponse(user)).thenReturn(userResponse);

        UserResponse response = userService.updateMySelf(request);

        assertSame(userResponse, response);
        assertEquals("encoded-new-password", user.getPassword());

        verify(userMapper).updateUser(request, user);
        verify(userRepository).save(user);
    }

    @Test
    void updateMySelf_WithNonExistingUser_ShouldThrowException() {
        UserUpdateRequest request = mock(UserUpdateRequest.class);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "unknown", null
                )
        );

        when(userRepository.findById("unknown"))
                .thenReturn(Optional.empty());

        assertThrows(
                RuntimeException.class,
                () -> userService.updateMySelf(request)
        );

        verify(userRepository, never()).save(any());
    }

    // ==================== GET USER BY ID ====================

    @Test
    void getUserById_WithExistingUser_ShouldReturnResponse() {
        when(userRepository.findById("user-01"))
                .thenReturn(Optional.of(user));

        when(userMapper.toResponse(user))
                .thenReturn(userResponse);

        UserResponse response = userService.getUserById("user-01");

        assertSame(userResponse, response);
        verify(userMapper).toResponse(user);
    }

    @Test
    void getUserById_WithNonExistingUser_ShouldThrowException() {
        when(userRepository.findById("unknown"))
                .thenReturn(Optional.empty());

        assertThrows(
                RuntimeException.class,
                () -> userService.getUserById("unknown")
        );

        verify(userMapper, never()).toResponse(any());
    }

    // ==================== GET MY INFORMATION ====================

    @Test
    void getMyInfor_WithExistingUser_ShouldReturnResponse() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "huumod", null
                )
        );

        when(userRepository.findByUsername("huumod"))
                .thenReturn(Optional.of(user));

        when(userMapper.toResponse(user))
                .thenReturn(userResponse);

        UserResponse response = userService.getMyInfor();

        assertSame(userResponse, response);

        verify(userRepository).findByUsername("huumod");
    }

    @Test
    void getMyInfor_WithNonExistingUser_ShouldThrowException() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "unknown", null
                )
        );

        when(userRepository.findByUsername("unknown"))
                .thenReturn(Optional.empty());

        AppException exception = assertThrows(
                AppException.class,
                () -> userService.getMyInfor()
        );

        assertEquals(ErrorCode.USER_NOT_FOUND, exception.getErrorCode());
    }

    @Test
    void getMyInfor_WithoutAuthentication_ShouldThrowException() {
        SecurityContextHolder.clearContext();

        assertThrows(
                NullPointerException.class,
                () -> userService.getMyInfor()
        );
    }

    // ==================== DELETE USER ====================

    @Test
    void deleteUser_ShouldDeleteUserAndProfile() {
        userService.deleteUser("user-01");

        verify(userRepository).deleteById("user-01");
        verify(profileClient).delete("user-01");
    }
}

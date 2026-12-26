package com.meal.identity.service;

import com.meal.contract.common.PageResponse;
import com.meal.contract.constant.RoleDefine;
import com.meal.contract.event.NotificationEvent;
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
import jakarta.transaction.Transactional;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashSet;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class UserService {

    UserMapper userMapper;
    UserRepository userRepository;
    PasswordEncoder passwordEncoder;
    RoleRepository roleRepository;
    ProfileClient profileClient;
    ProfileMapper profileMapper;
    KafkaTemplate<String, NotificationEvent> kafkaTemplate;

    @Transactional
    public UserResponse createUser(UserCreationRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new AppException(ErrorCode.USER_EXIST);
        }

        User user = userMapper.toUser(request);
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        HashSet<Role> roles = new HashSet<>();

        roleRepository.findById(RoleDefine.USER.name()).ifPresent(roles::add);
        user.setRoles(roles);

        try {
            user = userRepository.save(user);
        }catch (Exception e) {
            throw new AppException(ErrorCode.USER_EXIST);
        }

        var profileRequest = profileMapper.toProfileCreationRequest(request);
        profileRequest.setUserId(user.getId());
        profileRequest.setDob(user.getBirthday());

        profileClient.create(profileRequest);

        NotificationEvent notificationEvent = NotificationEvent.builder()
                .chanel("EMAIL")
                .recipient(user.getEmail())
                .subject("Welcome to shop meal")
                .body("Welcome to shop meal: " + user.getEmail())
                .build();

        try {
            kafkaTemplate.send("create-user", notificationEvent);
        }catch (Exception e) {
            log.info("Error sending email to create user", e);
            throw new AppException(ErrorCode.USER_NOT_CREATED);
        }

        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponse internalCreateUser(UserCreationRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new AppException(ErrorCode.USER_EXIST);
        }

        User user = userMapper.toUser(request);

        user.setPassword(passwordEncoder.encode(user.getPassword()));

        HashSet<Role> roles = new HashSet<>();
        roleRepository.findById(request.getRoles().toString()).ifPresent(roles::add);
        user.setRoles(roles);

        user = userRepository.save(user);

        var profileRequest = profileMapper.toProfileCreationRequest(request);
        profileRequest.setUserId(user.getId());
        profileRequest.setDob(user.getBirthday());

        profileClient.create(profileRequest);

        NotificationEvent notificationEvent = NotificationEvent.builder()
                .chanel("EMAIL")
                .recipient(user.getEmail())
                .subject("Welcome to shop meal")
                .body("Welcome to shop meal has role staff: " + user.getUsername())
                .build();

        try {
            kafkaTemplate.send("internal-create-staff", notificationEvent);
        }catch (Exception e) {
            log.info("Error sending email to internal create user", e);
            throw new AppException(ErrorCode.USER_NOT_CREATED);
        }

        return userMapper.toResponse(user);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<UserResponse> getAllUsers(int page, int size) {
        Sort sort = Sort.by("createdAt").descending();
        Pageable pageable = PageRequest.of(page-1, size, sort);
        var pageData = userRepository.findAll(pageable);

        return PageResponse.<UserResponse>builder()
                .currentPage(page)
                .pageSize(pageData.getSize())
                .totalPage(pageData.getTotalPages())
                .totalElements(pageData.getTotalElements())
                .data(pageData.stream()
                        .map(userMapper::toResponse)
                        .toList())
                .build();
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse updateUser(String userId, UserUpdateRequest request) {
        User user = userRepository.findById(userId).orElseThrow(
                () -> new RuntimeException("User not found!"));

        user.setPassword(passwordEncoder.encode(request.getPassword()));
        userMapper.updateUser(request, user);

        if (StringUtils.hasText(request.getPassword())) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }

        if (Objects.nonNull(request.getRoles())) {
            user.setRoles(new HashSet<>(roleRepository.findAllById(request.getRoles())));
        }

        return userMapper.toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateMySelf(UserUpdateRequest request) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findById(userId).orElseThrow(
                () -> new RuntimeException("User not found!"));

        user.setPassword(passwordEncoder.encode(request.getPassword()));
        userMapper.updateUser(request, user);

        return userMapper.toResponse(userRepository.save(user));
    }

    public UserResponse getUserById(String id) {
        User user = userRepository.findById(id).orElseThrow(
                () -> new RuntimeException("User not found!")
        );

        return userMapper.toResponse(user);
    }

    public UserResponse getMyInfor() {
        String username = Objects.requireNonNull(SecurityContextHolder.getContext().getAuthentication()).getName();

        var user = userRepository.findByUsername(username).orElseThrow(
                () -> new AppException(ErrorCode.USER_NOT_FOUND)
        );

        return userMapper.toResponse(user);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void deleteUser(String id) {
        userRepository.deleteById(id);
        profileClient.delete(id);
    }
}

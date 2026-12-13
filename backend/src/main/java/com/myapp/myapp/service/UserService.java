package com.myapp.myapp.service;

import java.util.List;
import java.util.Map;

import com.myapp.myapp.dto.UpdateProfileRequest;
import com.myapp.myapp.dto.UpdateUserRoleRequest;
import com.myapp.myapp.dto.UserResponse;
import com.myapp.myapp.exception.ResourceNotFoundException;
import com.myapp.myapp.mapper.UserMapper;
import com.myapp.myapp.model.Role;
import com.myapp.myapp.model.User;
import com.myapp.myapp.repository.RoleRepository;
import com.myapp.myapp.repository.UserRepository;
import com.myapp.myapp.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserMapper userMapper;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public UserResponse getProfile(Long userId) {
        User user = findUserOrThrow(userId);
        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = findUserOrThrow(userId);
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setPhone(StringUtils.hasText(request.phone()) ? request.phone().trim() : null);
        return userMapper.toResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> fetchAllUsers() {
        return userRepository.findAll().stream()
                .map(userMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse fetchUser(Long id) {
        return userMapper.toResponse(findUserOrThrow(id));
    }

    @Transactional
    public UserResponse updateUserRole(AuthenticatedUser admin, Long targetUserId, UpdateUserRoleRequest request) {
        User targetUser = findUserOrThrow(targetUserId);
        Role newRole = roleRepository.findByCode(request.role())
                .orElseThrow(() -> new ResourceNotFoundException("Vai trò không tồn tại"));

        targetUser.setRole(newRole);
        if (request.active() != null) {
            targetUser.setActive(request.active());
        }
        User saved = userRepository.save(targetUser);

        auditLogService.record(
                admin != null ? admin.getId() : null,
                "USER_ROLE_UPDATED",
                "USER",
                saved.getId().toString(),
                Map.of("role", saved.getRoleCode().name(), "active", saved.isActive()));

        return userMapper.toResponse(saved);
    }

    private User findUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User không tồn tại"));
    }
}

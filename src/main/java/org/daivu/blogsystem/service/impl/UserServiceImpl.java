package org.daivu.blogsystem.service.impl;

import lombok.RequiredArgsConstructor;
import org.daivu.blogsystem.dto.request.ChangePasswordRequest;
import org.daivu.blogsystem.dto.request.UserCreateRequest;
import org.daivu.blogsystem.dto.request.UserSearchCriteria;
import org.daivu.blogsystem.dto.request.UserUpdateRequest;
import org.daivu.blogsystem.dto.response.PageResponse;
import org.daivu.blogsystem.dto.response.UserResponse;
import org.daivu.blogsystem.entity.Role;
import org.daivu.blogsystem.entity.User;
import org.daivu.blogsystem.exception.AppException;
import org.daivu.blogsystem.exception.ErrorCode;
import org.daivu.blogsystem.repository.UserRepository;
import org.daivu.blogsystem.security.AuthUserCache;
import org.daivu.blogsystem.security.CurrentUserProvider;
import org.daivu.blogsystem.service.UserService;
import org.daivu.blogsystem.specification.UserSpecification;
import org.daivu.blogsystem.util.PageableUtils;
import org.daivu.blogsystem.util.UsernameUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class UserServiceImpl implements UserService {

    private static final Set<String> SORTABLE_FIELDS = Set.of("id", "username", "email", "createdAt");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserProvider currentUserProvider;
    private final AuthUserCache authUserCache;

    @Override
    public UserResponse createUser(UserCreateRequest request) {
        String username = UsernameUtils.normalize(request.username());

        if (userRepository.existsByUsername(username)) {
            throw new AppException(ErrorCode.USERNAME_EXISTED);
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new AppException(ErrorCode.EMAIL_EXISTED);
        }

        User user = User.builder()
                .username(username)
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .fullName(request.fullName())
                .role(request.role() != null ? request.role() : Role.USER)
                .enabled(true)
                .build();

        return UserResponse.from(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        User target = findActiveById(id);
        User viewer = currentUserProvider.getCurrentUser();

        boolean canSeeEverything = viewer.getRole() == Role.ADMIN || viewer.getId().equals(target.getId());
        return canSeeEverything ? UserResponse.from(target) : UserResponse.publicProfile(target);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser() {
        return UserResponse.from(currentUserProvider.getCurrentUser());
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> searchUsers(UserSearchCriteria criteria, Pageable pageable) {
        Pageable safePageable = PageableUtils.validate(
                pageable, SORTABLE_FIELDS, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<User> page = userRepository.findAll(UserSpecification.withCriteria(criteria), safePageable);
        return PageResponse.from(page.map(UserResponse::from));
    }

    @Override
    public UserResponse updateUser(Long id, UserUpdateRequest request) {
        User target = findActiveById(id);
        User current = currentUserProvider.getCurrentUser();
        boolean isAdmin = current.getRole() == Role.ADMIN;
        boolean isSelf = current.getId().equals(target.getId());

        if (!isAdmin && !isSelf) {
            throw new AppException(ErrorCode.ACCESS_DENIED);
        }

        if (request.email() != null && !request.email().equals(target.getEmail())) {
            if (userRepository.existsByEmail(request.email())) {
                throw new AppException(ErrorCode.EMAIL_EXISTED);
            }
            target.setEmail(request.email());
        }
        if (request.fullName() != null) {
            target.setFullName(request.fullName());
        }

        if (request.enabled() != null) {
            if (!isAdmin) {
                throw new AppException(ErrorCode.ACCESS_DENIED);
            }
            if (isSelf && !request.enabled()) {
                throw new AppException(ErrorCode.SELF_ACTION_FORBIDDEN);
            }
            target.setEnabled(request.enabled());
        }

        User saved = userRepository.save(target);
        authUserCache.evictAfterCommit(saved.getUsername());
        return UserResponse.from(saved);
    }

    @Override
    public void changePassword(ChangePasswordRequest request) {
        User current = currentUserProvider.getCurrentUser();

        if (!passwordEncoder.matches(request.currentPassword(), current.getPassword())) {
            throw new AppException(ErrorCode.INVALID_CURRENT_PASSWORD);
        }
        current.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(current);
    }

    @Override
    public void deleteUser(Long id) {
        User current = currentUserProvider.getCurrentUser();
        User target = findActiveById(id);

        if (current.getId().equals(target.getId())) {
            throw new AppException(ErrorCode.SELF_ACTION_FORBIDDEN);
        }

        target.setDeletedAt(LocalDateTime.now());
        userRepository.save(target);
        authUserCache.evictAfterCommit(target.getUsername());
    }

    private User findActiveById(Long id) {
        return userRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }
}

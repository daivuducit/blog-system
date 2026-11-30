package org.daivu.blogsystem.service;

import org.daivu.blogsystem.dto.request.ChangePasswordRequest;
import org.daivu.blogsystem.dto.request.UserCreateRequest;
import org.daivu.blogsystem.dto.request.UserSearchCriteria;
import org.daivu.blogsystem.dto.request.UserUpdateRequest;
import org.daivu.blogsystem.dto.response.PageResponse;
import org.daivu.blogsystem.dto.response.UserResponse;
import org.springframework.data.domain.Pageable;

public interface UserService {

    UserResponse createUser(UserCreateRequest request);

    UserResponse getUserById(Long id);

    UserResponse getCurrentUser();

    PageResponse<UserResponse> searchUsers(UserSearchCriteria criteria, Pageable pageable);

    UserResponse updateUser(Long id, UserUpdateRequest request);

    void changePassword(ChangePasswordRequest request);

    void deleteUser(Long id);
}

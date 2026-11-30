package org.daivu.blogsystem.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.daivu.blogsystem.entity.Role;
import org.daivu.blogsystem.entity.User;

import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record UserResponse(
        Long id,
        String username,
        String email,
        String fullName,
        Role role,
        Boolean enabled,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.isEnabled(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }

    public static UserResponse publicProfile(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                null,
                user.getFullName(),
                null,
                null,
                user.getCreatedAt(),
                null
        );
    }
}

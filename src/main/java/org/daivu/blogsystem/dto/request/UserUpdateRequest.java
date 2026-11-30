package org.daivu.blogsystem.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
        @Email(message = "Email must be a valid email address")
        String email,

        @Size(max = 100, message = "Full name must not exceed 100 characters")
        String fullName,

        Boolean enabled
) {
}

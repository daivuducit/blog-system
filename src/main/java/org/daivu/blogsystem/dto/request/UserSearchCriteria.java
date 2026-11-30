package org.daivu.blogsystem.dto.request;

import org.daivu.blogsystem.entity.Role;

public record UserSearchCriteria(
        String keyword,
        Role role,
        Boolean enabled
) {
}

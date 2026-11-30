package org.daivu.blogsystem.security;

import org.daivu.blogsystem.entity.User;

public record CachedAuthUser(Long id, String username, String role, boolean enabled) {

    public static CachedAuthUser from(User user) {
        return new CachedAuthUser(user.getId(), user.getUsername(), user.getRole().name(), user.isEnabled());
    }
}

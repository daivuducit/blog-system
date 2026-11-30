package org.daivu.blogsystem.security;

import lombok.RequiredArgsConstructor;
import org.daivu.blogsystem.entity.User;
import org.daivu.blogsystem.exception.AppException;
import org.daivu.blogsystem.exception.ErrorCode;
import org.daivu.blogsystem.repository.UserRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class CurrentUserProvider {

    private final UserRepository userRepository;

    public Optional<User> findCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return userRepository.findByUsernameAndDeletedAtIsNull(authentication.getName());
    }

    public User getCurrentUser() {
        return findCurrentUser().orElseThrow(() -> new AppException(ErrorCode.UNAUTHENTICATED));
    }
}

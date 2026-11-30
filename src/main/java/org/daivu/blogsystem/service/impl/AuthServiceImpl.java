package org.daivu.blogsystem.service.impl;

import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.daivu.blogsystem.dto.request.LoginRequest;
import org.daivu.blogsystem.dto.request.RegisterRequest;
import org.daivu.blogsystem.dto.response.AuthResponse;
import org.daivu.blogsystem.dto.response.UserResponse;
import org.daivu.blogsystem.entity.Role;
import org.daivu.blogsystem.entity.User;
import org.daivu.blogsystem.exception.AppException;
import org.daivu.blogsystem.exception.ErrorCode;
import org.daivu.blogsystem.repository.UserRepository;
import org.daivu.blogsystem.security.JwtService;
import org.daivu.blogsystem.security.LoginRateLimiter;
import org.daivu.blogsystem.security.TokenBlacklistService;
import org.daivu.blogsystem.service.AuthService;
import org.daivu.blogsystem.util.UsernameUtils;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final TokenBlacklistService tokenBlacklistService;
    private final LoginRateLimiter loginRateLimiter;

    @Override
    @Transactional
    public UserResponse register(RegisterRequest request) {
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
                .role(Role.USER)
                .enabled(true)
                .build();

        return UserResponse.from(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request, String clientIp) {
        String username = UsernameUtils.normalize(request.username());

        loginRateLimiter.assertNotLocked(clientIp, username);

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, request.password()));
        } catch (DisabledException e) {
            boolean passwordCorrect = userRepository.findByUsernameAndDeletedAtIsNull(username)
                    .map(user -> passwordEncoder.matches(request.password(), user.getPassword()))
                    .orElse(false);
            if (passwordCorrect) {
                throw new AppException(ErrorCode.ACCOUNT_DISABLED);
            }
            loginRateLimiter.recordFailure(clientIp, username);
            throw new BadCredentialsException("Invalid credentials");
        } catch (BadCredentialsException e) {
            loginRateLimiter.recordFailure(clientIp, username);
            throw e;
        }

        loginRateLimiter.reset(clientIp, username);

        UserDetails principal = (UserDetails) authentication.getPrincipal();
        User user = userRepository.findByUsernameAndDeletedAtIsNull(principal.getUsername())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs() / 1000,
                UserResponse.from(user));
    }

    @Override
    public void logout(String token) {
        Claims claims = jwtService.decodeJwt(token);
        tokenBlacklistService.blacklist(claims.getId(), claims.getExpiration().toInstant());
    }
}

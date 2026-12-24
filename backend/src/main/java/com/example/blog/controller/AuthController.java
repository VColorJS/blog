package com.example.blog.controller;

import com.example.blog.common.ApiResponse;
import com.example.blog.config.AppProperties;
import com.example.blog.dto.LoginRequest;
import com.example.blog.dto.PasswordChangeRequest;
import com.example.blog.entity.User;
import com.example.blog.security.JwtUtil;
import com.example.blog.service.AuthService;
import com.example.blog.vo.UserVO;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtUtil jwtUtil;
    private final AppProperties props;

    public AuthController(AuthService authService, JwtUtil jwtUtil, AppProperties props) {
        this.authService = authService;
        this.jwtUtil = jwtUtil;
        this.props = props;
    }

    @PostMapping("/login")
    public ApiResponse<UserVO> login(@Valid @RequestBody LoginRequest req, HttpServletResponse response) {
        User user = authService.authenticate(req.email(), req.password());
        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole());
        ResponseCookie cookie = ResponseCookie.from(props.getJwt().getCookieName(), token)
                .httpOnly(true)
                .secure(props.getJwt().isCookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ofMillis(jwtUtil.getExpireMillis()))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return ApiResponse.ok(new UserVO(user.getId(), user.getEmail(), user.getName(), user.getRole()));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(props.getJwt().getCookieName(), "")
                .httpOnly(true)
                .secure(props.getJwt().isCookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ZERO)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return ApiResponse.ok();
    }

    @GetMapping("/me")
    public ApiResponse<UserVO> me(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return ApiResponse.ok(authService.getUserVO(userId));
    }

    @PostMapping("/password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody PasswordChangeRequest req, Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        authService.changePassword(userId, req.currentPassword(), req.newPassword());
        return ApiResponse.ok();
    }
}

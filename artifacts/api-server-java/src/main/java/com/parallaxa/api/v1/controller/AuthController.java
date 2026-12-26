package com.parallaxa.api.v1.controller;

import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.dto.AuthResponse;
import com.parallaxa.api.dto.UserDto;
import com.parallaxa.api.exception.ApiException;
import com.parallaxa.api.exception.ErrorCode;
import com.parallaxa.api.security.JwtService;
import com.parallaxa.api.service.AuthService;
import com.parallaxa.api.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * v1 Authentication Controller.
 *
 * Endpoints:
 *   POST   /api/v1/auth/register        — register (multipart or JSON)
 *   POST   /api/v1/auth/login           — login
 *   POST   /api/v1/auth/logout          — logout (client-side token invalidation)
 *   GET    /api/v1/auth/me              — current user profile
 *   POST   /api/v1/auth/forgot-password — password reset request
 *   POST   /api/v1/auth/reset-password  — password reset confirm
 *   GET    /api/v1/auth/check-username  — username availability
 *   GET    /api/v1/auth/suggest-usernames — username suggestions
 *   POST   /api/v1/auth/2fa/setup       — 2FA setup
 *   POST   /api/v1/auth/2fa/enable      — enable 2FA
 *   POST   /api/v1/auth/2fa/disable     — disable 2FA
 *   POST   /api/v1/auth/2fa/verify      — 2FA verify & login
 */
@Slf4j
@Validated
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController extends BaseApiController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final UserService userService;

    @PostMapping(value = "/register", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @RequestParam String username,
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam String displayName,
            @RequestParam(required = false) String dateOfBirth,
            @RequestParam(required = false) MultipartFile faceImage,
            HttpServletRequest request) {

        log.info("v1 registration attempt for username: {}, email: {}", username, email);

        AuthResponse response = authService.register(
                username, email, password, displayName, dateOfBirth, faceImage);

        return created(response, request);
    }

    @PostMapping(value = "/register", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<AuthResponse>> registerJson(
            @RequestBody Map<String, String> body,
            HttpServletRequest request) {

        String username = body.get("username");
        String email = body.get("email");
        String password = body.get("password");
        String displayName = body.get("displayName");
        String dateOfBirth = body.get("dateOfBirth");

        if (username == null || email == null || password == null || displayName == null) {
            throw new ApiException(ErrorCode.MISSING_REQUIRED_FIELD,
                    "username, email, password, displayName");
        }

        AuthResponse response = authService.register(
                username, email, password, displayName, dateOfBirth, null);

        return created(response, request);
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @RequestBody Map<String, String> body,
            HttpServletRequest request) {

        String email = body.get("email");
        String password = body.get("password");

        if (email == null || password == null) {
            throw new ApiException(ErrorCode.MISSING_REQUIRED_FIELD, "email, password");
        }

        var loginRequest = new com.parallaxa.api.dto.LoginRequest();
        loginRequest.setEmail(email);
        loginRequest.setPassword(password);

        AuthResponse response = authService.login(loginRequest);
        return ok(response, request);
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request) {
        // Stateless JWT — client discards token. Endpoint exists for API completeness.
        return noContent(request);
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserDto>> getMe(
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        UserDto userDto = userService.getUser(userDetails.getUsername());
        return ok(userDto, request);
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(
            @RequestBody Map<String, String> body,
            HttpServletRequest request) {

        String email = body.get("email");
        if (email == null || email.isBlank()) {
            throw new ApiException(ErrorCode.MISSING_REQUIRED_FIELD, "email");
        }

        authService.forgotPassword(email);
        return accepted(null, request);
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @RequestBody Map<String, String> body,
            HttpServletRequest request) {

        String token = body.get("token");
        String password = body.get("password");

        if (token == null || password == null) {
            throw new ApiException(ErrorCode.MISSING_REQUIRED_FIELD, "token, password");
        }

        authService.resetPassword(token, password);
        return ok(null, request);
    }

    @GetMapping("/check-username")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> checkUsername(
            @RequestParam String username,
            HttpServletRequest request) {

        if (username == null || username.isBlank()) {
            throw new ApiException(ErrorCode.MISSING_REQUIRED_FIELD, "username");
        }
        boolean available = authService.isUsernameAvailable(username);
        return ok(Map.of("available", available), request);
    }

    @GetMapping("/suggest-usernames")
    public ResponseEntity<ApiResponse<Map<String, Object>>> suggestUsernames(
            @RequestParam String username,
            HttpServletRequest request) {

        if (username == null || username.isBlank()) {
            throw new ApiException(ErrorCode.MISSING_REQUIRED_FIELD, "username");
        }
        var suggestions = authService.suggestUsernames(username);
        return ok(Map.of("suggestions", suggestions), request);
    }

    @PostMapping("/2fa/setup")
    public ResponseEntity<ApiResponse<Map<String, Object>>> setup2FA(
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        var result = authService.setup2FA(userDetails.getUsername());
        return ok(result.getData(), request);
    }

    @PostMapping("/2fa/enable")
    public ResponseEntity<ApiResponse<Map<String, Object>>> enable2FA(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Map<String, String> body,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        String code = body.get("code");
        if (code == null) {
            throw new ApiException(ErrorCode.MISSING_REQUIRED_FIELD, "code");
        }

        var result = authService.enable2FA(userDetails.getUsername(), code);
        return ok(result.getData(), request);
    }

    @PostMapping("/2fa/disable")
    public ResponseEntity<ApiResponse<Map<String, Object>>> disable2FA(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Map<String, String> body,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        String code = body.get("code");
        if (code == null) {
            throw new ApiException(ErrorCode.MISSING_REQUIRED_FIELD, "code");
        }

        var result = authService.disable2FA(userDetails.getUsername(), code);
        return ok(result.getData(), request);
    }

    @PostMapping("/2fa/verify")
    public ResponseEntity<ApiResponse<AuthResponse>> verify2FA(
            @RequestBody Map<String, String> body,
            HttpServletRequest request) {

        String email = body.get("email");
        String code = body.get("code");

        if (email == null || code == null) {
            throw new ApiException(ErrorCode.MISSING_REQUIRED_FIELD, "email, code");
        }

        AuthResponse response = authService.verify2FA(email, code);
        return ok(response, request);
    }
}

package com.financevault.backend.auth;

import com.financevault.backend.auth.dto.AuthResponse;
import com.financevault.backend.auth.dto.ForgotPasswordRequest;
import com.financevault.backend.auth.dto.LoginRequest;
import com.financevault.backend.auth.dto.LoginResponse;
import com.financevault.backend.auth.dto.RefreshRequest;
import com.financevault.backend.auth.dto.RegisterRequest;
import com.financevault.backend.auth.dto.ResetPasswordRequest;
import com.financevault.backend.auth.dto.TwoFactorChallengeRequest;
import com.financevault.backend.auth.dto.TwoFactorCodeRequest;
import com.financevault.backend.auth.dto.TwoFactorSetupResponse;
import com.financevault.backend.auth.dto.TwoFactorStatusResponse;
import com.financevault.backend.auth.dto.UserProfileDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/2fa/challenge")
    public AuthResponse completeTwoFactorChallenge(@Valid @RequestBody TwoFactorChallengeRequest request) {
        return authService.completeTwoFactorChallenge(request);
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request.refreshToken());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request.refreshToken());
    }

    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
    }

    @GetMapping("/me")
    public UserProfileDto me(@AuthenticationPrincipal User user) {
        return UserProfileDto.from(user);
    }

    @GetMapping("/2fa/status")
    public TwoFactorStatusResponse twoFactorStatus(@AuthenticationPrincipal User user) {
        return authService.getTwoFactorStatus(user.getId());
    }

    @PostMapping("/2fa/setup")
    public TwoFactorSetupResponse setupTwoFactor(@AuthenticationPrincipal User user) {
        return authService.setupTwoFactor(user.getId());
    }

    @PostMapping("/2fa/verify")
    public void verifyTwoFactor(@AuthenticationPrincipal User user, @Valid @RequestBody TwoFactorCodeRequest request) {
        authService.confirmTwoFactor(user.getId(), request.code());
    }

    @PostMapping("/2fa/disable")
    public void disableTwoFactor(@AuthenticationPrincipal User user, @Valid @RequestBody TwoFactorCodeRequest request) {
        authService.disableTwoFactor(user.getId(), request.code());
    }
}

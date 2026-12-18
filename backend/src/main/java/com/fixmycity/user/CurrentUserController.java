package com.fixmycity.user;

import com.fixmycity.user.dto.CurrentUserResponse;
import com.fixmycity.user.dto.ChangePasswordRequest;
import org.springframework.http.HttpStatus;
import com.fixmycity.user.dto.UpdateProfileRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
public class CurrentUserController {
    private final CurrentUserService currentUserService;
    public CurrentUserController(CurrentUserService currentUserService) {
        this.currentUserService = currentUserService;
    }
    @GetMapping("/me")
    public CurrentUserResponse getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        return currentUserService.getCurrentUser(jwt.getSubject());
    }
    @PatchMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChangePasswordRequest request) {
        currentUserService.changePassword(jwt.getSubject(), request);
    }

    @PatchMapping("/me")
    public CurrentUserResponse updateCurrentUser(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateProfileRequest request) {
        return currentUserService.updateProfile(jwt.getSubject(), request);
    }
}

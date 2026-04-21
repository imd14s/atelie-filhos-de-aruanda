package com.atelie.ecommerce.api.user;

import com.atelie.ecommerce.application.dto.user.ChangePasswordRequest;
import com.atelie.ecommerce.application.dto.user.UpdatePhotoRequest;
import com.atelie.ecommerce.application.dto.user.UpdateProfileRequest;
import com.atelie.ecommerce.application.dto.user.UserProfileResponse;
import com.atelie.ecommerce.application.service.user.UserDeletionService;
import com.atelie.ecommerce.application.service.user.UserProfileService;
import com.atelie.ecommerce.application.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Controller for managing the authenticated user's profile.
 * All endpoints require authentication via @PreAuthorize.
 */
@RestController
@RequestMapping("/api/users/profile")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class UserProfileController {

    private final UserProfileService userProfileService;
    private final UserDeletionService userDeletionService;

    /**
     * Retrieves the complete profile of the authenticated user.
     * @param principal Authenticated user principal (injected by Spring Security).
     * @return User profile model.
     */
    @GetMapping
    public ResponseEntity<UserProfileResponse> getProfile(@AuthenticationPrincipal UserPrincipal principal) {
        var domain = userProfileService.getProfile(UUID.fromString(principal.getId()));
        var apiData = domain.toApiData();
        return ResponseEntity.ok(UserProfileResponse.builder()
            .id(apiData.id()).name(apiData.name()).email(apiData.email())
            .role(apiData.role()).photoUrl(apiData.photoUrl()).googleId(apiData.googleId())
            .emailVerified(apiData.emailVerified()).cellphone(apiData.cellphone())
            .birthDate(apiData.birthDate()).gender(apiData.gender())
            .subscribedNewsletter(apiData.subscribedNewsletter()).build());
    }

    /**
     * Updates basic profile information.
     * @param request Update data.
     * @param principal Authenticated user principal.
     * @return Updated profile model.
     */
    @PutMapping
    public ResponseEntity<UserProfileResponse> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        var domain = userProfileService.updateProfile(UUID.fromString(principal.getId()), request);
        var apiData = domain.toApiData();
        return ResponseEntity.ok(UserProfileResponse.builder()
            .id(apiData.id()).name(apiData.name()).email(apiData.email())
            .role(apiData.role()).photoUrl(apiData.photoUrl()).googleId(apiData.googleId())
            .emailVerified(apiData.emailVerified()).cellphone(apiData.cellphone())
            .birthDate(apiData.birthDate()).gender(apiData.gender())
            .subscribedNewsletter(apiData.subscribedNewsletter()).build());
    }

    /**
     * Updates the profile photo.
     * @param request Object containing the new photo URL.
     * @param principal Authenticated user principal.
     * @return Updated profile model.
     */
    @PatchMapping("/photo")
    public ResponseEntity<UserProfileResponse> updatePhoto(
            @Valid @RequestBody UpdatePhotoRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        var domain = userProfileService.updatePhoto(UUID.fromString(principal.getId()), request.photoUrl());
        var apiData = domain.toApiData();
        return ResponseEntity.ok(UserProfileResponse.builder()
            .id(apiData.id()).name(apiData.name()).email(apiData.email())
            .role(apiData.role()).photoUrl(apiData.photoUrl()).googleId(apiData.googleId())
            .emailVerified(apiData.emailVerified()).cellphone(apiData.cellphone())
            .birthDate(apiData.birthDate()).gender(apiData.gender())
            .subscribedNewsletter(apiData.subscribedNewsletter()).build());
    }

    /**
     * Changes the user's password.
     * @param request Password change information.
     * @param principal Authenticated user principal.
     * @return 200 OK.
     */
    @PostMapping("/password")
    public ResponseEntity<Void> changePassword(
            @Valid @RequestBody com.atelie.ecommerce.application.dto.user.ChangePasswordRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        var domainRequest = new com.atelie.ecommerce.domain.user.dto.ChangePasswordRequest(
            request.getCurrentPassword(), request.getNewPassword(), request.getConfirmPassword()
        );
        userProfileService.changePassword(UUID.fromString(principal.getId()), domainRequest);
        return ResponseEntity.ok().build();
    }

    /**
     * Requests permanent account deletion.
     * @param principal Authenticated user principal.
     * @return 200 OK.
     */
    @DeleteMapping
    public ResponseEntity<Void> deleteAccount(@AuthenticationPrincipal UserPrincipal principal) {
        userDeletionService.deleteUser(UUID.fromString(principal.getId()));
        return ResponseEntity.noContent().build();
    }
}

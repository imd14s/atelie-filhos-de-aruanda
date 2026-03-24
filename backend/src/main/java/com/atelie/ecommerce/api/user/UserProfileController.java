package com.atelie.ecommerce.api.user;

import com.atelie.ecommerce.api.user.dto.ChangePasswordRequest;
import com.atelie.ecommerce.api.user.dto.UpdateProfileRequest;
import com.atelie.ecommerce.api.user.dto.UserProfileResponse;
import com.atelie.ecommerce.application.service.user.UserDeletionService;
import com.atelie.ecommerce.application.service.user.UserProfileService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.infrastructure.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/users/profile")
@RequiredArgsConstructor
public class UserProfileController {

    private final UserRepository userRepository;
    private final UserProfileService userProfileService;
    private final UserDeletionService userDeletionService;
    private final com.atelie.ecommerce.infrastructure.service.media.MediaStorageService mediaStorageService;

    @GetMapping
    public ResponseEntity<UserProfileResponse> getProfile(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null) {
            return ResponseEntity.status(401).build();
        }

        User user = userRepository.findById(UUID.fromString(principal.getId()))
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado"));

        return ResponseEntity.ok(UserProfileResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole() != null ? user.getRole().name() : null)
                .photoUrl(user.getPhotoUrl())
                .googleId(user.getGoogleId())
                .emailVerified(user.getEmailVerified())
                .cellphone(user.getCellphone())
                .birthDate(user.getBirthDate())
                .gender(user.getGender())
                .build());
    }

    @PatchMapping
    public ResponseEntity<Void> updateProfile(@AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateProfileRequest request) {
        if (principal == null) {
            return ResponseEntity.status(401).build();
        }

        userProfileService.updateProfile(UUID.fromString(principal.getId()), request);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/photo")
    public ResponseEntity<Void> updatePhoto(@AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, String> payload) {
        if (principal == null) {
            return ResponseEntity.status(401).build();
        }

        String photoUrl = payload.get("photoUrl");
        User user = userRepository.findById(UUID.fromString(principal.getId()))
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado"));

        // Delete old photo from Cloudinary
        if (user.getPhotoUrl() != null && !user.getPhotoUrl().equals(photoUrl)) {
            mediaStorageService.delete(user.getPhotoUrl());
        }

        user.setPhotoUrl(photoUrl);
        userRepository.save(user);

        return ResponseEntity.ok().build();
    }

    @PostMapping("/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request) {
        if (principal == null) {
            return ResponseEntity.status(401).build();
        }

        userProfileService.changePassword(UUID.fromString(principal.getId()), request);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteProfile(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null) {
            return ResponseEntity.status(401).build();
        }

        userDeletionService.deleteUser(UUID.fromString(principal.getId()));
        return ResponseEntity.noContent().build();
    }
}

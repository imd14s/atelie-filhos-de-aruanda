package com.atelie.ecommerce.api.user;

import java.util.UUID;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.auth.ChangePasswordRequest;
import com.atelie.ecommerce.application.dto.user.UpdatePhotoRequest;
import com.atelie.ecommerce.application.dto.user.UpdateProfileRequest;
import com.atelie.ecommerce.application.dto.user.UserProfileResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.user.UserDeletionService;
import com.atelie.ecommerce.application.service.user.UserProfileService;

/**
 * Controller for managing the authenticated user's profile. All endpoints
 * require authentication via @PreAuthorize.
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
	 *
	 * @param principal
	 *            Authenticated user principal (injected by Spring Security).
	 * @return User profile model.
	 */
	@GetMapping
	public ResponseEntity<UserProfileResponse> getProfile(@AuthenticationPrincipal UserPrincipal principal) {
		var domain = userProfileService.getProfile(UUID.fromString(principal.getId()));
		var apiData = domain.toApiData();
		return ResponseEntity.ok(UserProfileResponse.builder().id(apiData.id()).title(apiData.name())
				.email(apiData.email()).role(apiData.role()).photoUrl(apiData.photoUrl()).googleId(apiData.googleId())
				.emailVerified(apiData.emailVerified()).cellphone(apiData.cellphone()).document(apiData.document())
				.documentType(apiData.documentType()).birthDate(apiData.birthDate()).gender(apiData.gender())
				.subscribedNewsletter(apiData.subscribedNewsletter()).build());
	}

	/**
	 * Updates basic profile information.
	 *
	 * @param request
	 * Update data.
	 * @param principal
	 * Authenticated user principal.
	 * @return Updated profile model.
	 */
	@PutMapping
	public ResponseEntity<UserProfileResponse> updateProfile(@Valid @RequestBody UpdateProfileRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		var domain = userProfileService.updateProfile(UUID.fromString(principal.getId()), request);
		var apiData = domain.toApiData();
		return ResponseEntity.ok(UserProfileResponse.builder().id(apiData.id()).title(apiData.name())
				.email(apiData.email()).role(apiData.role()).photoUrl(apiData.photoUrl()).googleId(apiData.googleId())
				.emailVerified(apiData.emailVerified()).cellphone(apiData.cellphone()).document(apiData.document())
				.documentType(apiData.documentType()).birthDate(apiData.birthDate()).gender(apiData.gender())
				.subscribedNewsletter(apiData.subscribedNewsletter()).build());
	}

	/**
	 * Partially updates profile information (partial update per RESTful convention).
	 *
	 * @param request
	 * Partial update data (only non-null fields will be updated).
	 * @param principal
	 * Authenticated user principal.
	 * @return Updated profile model.
	 */
	@PatchMapping
	public ResponseEntity<UserProfileResponse> patchProfile(@Valid @RequestBody UpdateProfileRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		var domain = userProfileService.updateProfile(UUID.fromString(principal.getId()), request);
		var apiData = domain.toApiData();
		return ResponseEntity.ok(UserProfileResponse.builder().id(apiData.id()).title(apiData.name())
				.email(apiData.email()).role(apiData.role()).photoUrl(apiData.photoUrl()).googleId(apiData.googleId())
				.emailVerified(apiData.emailVerified()).cellphone(apiData.cellphone()).document(apiData.document())
				.documentType(apiData.documentType()).birthDate(apiData.birthDate()).gender(apiData.gender())
				.subscribedNewsletter(apiData.subscribedNewsletter()).build());
	}

	/**
	 * Updates the profile photo.
	 *
	 * @param request
	 * Object containing the new photo URL.
	 * @param principal
	 * Authenticated user principal.
	 * @return Updated profile model.
	 */
	@PatchMapping("/photo")
	public ResponseEntity<UserProfileResponse> updatePhoto(@Valid @RequestBody UpdatePhotoRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		var domain = userProfileService.updatePhoto(UUID.fromString(principal.getId()), request.photoUrl());
		var apiData = domain.toApiData();
		return ResponseEntity.ok(UserProfileResponse.builder().id(apiData.id()).title(apiData.name())
				.email(apiData.email()).role(apiData.role()).photoUrl(apiData.photoUrl()).googleId(apiData.googleId())
				.emailVerified(apiData.emailVerified()).cellphone(apiData.cellphone()).document(apiData.document())
				.documentType(apiData.documentType()).birthDate(apiData.birthDate()).gender(apiData.gender())
				.subscribedNewsletter(apiData.subscribedNewsletter()).build());
	}

	/**
	 * Changes the user's password.
	 *
	 * @param request
	 *            Password change information.
	 * @param principal
	 *            Authenticated user principal.
	 * @return 200 OK.
	 */
	@PostMapping("/password")
	public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		userProfileService.changePassword(UUID.fromString(principal.getId()), request);
		return ResponseEntity.ok().build();
	}

	/**
	 * Requests permanent account deletion.
	 *
	 * @param principal
	 *            Authenticated user principal.
	 * @return 200 OK.
	 */
	@DeleteMapping
	public ResponseEntity<Void> deleteAccount(@AuthenticationPrincipal UserPrincipal principal) {
		userDeletionService.deleteUser(UUID.fromString(principal.getId()));
		return ResponseEntity.noContent().build();
	}
}

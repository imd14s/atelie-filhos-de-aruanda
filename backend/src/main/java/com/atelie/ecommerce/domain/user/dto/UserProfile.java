package com.atelie.ecommerce.domain.user.dto;

import java.time.LocalDate;
import java.util.UUID;

public record UserProfile(UUID id, String name, String email, String role, String photoUrl, String googleId,
		Boolean emailVerified, String cellphone, String document, String documentType, LocalDate birthDate,
		String gender, Boolean subscribedNewsletter) {
	/**
	 * Creates a UserProfile from a User domain model.
	 * Maps all profile fields including document and documentType.
	 *
	 * @param user the domain User entity
	 * @return UserProfile record with all profile data
	 */
	public static UserProfile fromDomain(com.atelie.ecommerce.domain.auth.model.User user) {
		return new UserProfile(user.getId(), user.getName(), user.getEmail(),
			user.getRole() != null ? user.getRole().name() : null, user.getPhotoUrl(), user.getGoogleId(),
			user.getEmailVerified(), user.getCellphone(), user.getDocument(), user.getDocumentType(),
			user.getBirthDate(), user.getGender(), user.getSubscribedNewsletter());
	}

	public record ApiData(UUID id, String name, String email, String role, String photoUrl, String googleId,
			Boolean emailVerified, String cellphone, String document, String documentType, LocalDate birthDate,
			String gender, Boolean subscribedNewsletter) {
	}

	/**
	 * Converts this UserProfile to an ApiData record for API layer consumption.
	 * Includes document and documentType fields for profile response.
	 *
	 * @return ApiData record with all profile fields
	 */
	public ApiData toApiData() {
		return new ApiData(id, name, email, role, photoUrl, googleId, emailVerified, cellphone, document,
				documentType, birthDate, gender, subscribedNewsletter);
	}
}

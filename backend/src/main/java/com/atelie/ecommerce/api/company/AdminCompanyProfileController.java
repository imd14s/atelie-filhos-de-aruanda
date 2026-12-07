package com.atelie.ecommerce.api.company;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.company.CompanyProfilePayload;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.company.CompanyProfileService;

/**
 * Cadastro único da empresa no painel administrativo.
 */
@RestController
@RequestMapping("/api/admin/company")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminCompanyProfileController {

	private final CompanyProfileService profileService;
	private final CompanyProfileApiMapper mapper;

	/**
	 * Lê o cadastro da empresa.
	 *
	 * @return cadastro
	 */
	@GetMapping
	public ResponseEntity<CompanyProfilePayload> get() {
		return ResponseEntity.ok(mapper.toPayload(profileService.current()));
	}

	/**
	 * Salva o cadastro da empresa.
	 *
	 * @param request   cadastro
	 * @param principal admin
	 * @return cadastro salvo
	 */
	@PutMapping
	public ResponseEntity<CompanyProfilePayload> update(@Valid @RequestBody CompanyProfilePayload request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(mapper.toPayload(profileService.update(mapper.toDomain(request), principal)));
	}
}

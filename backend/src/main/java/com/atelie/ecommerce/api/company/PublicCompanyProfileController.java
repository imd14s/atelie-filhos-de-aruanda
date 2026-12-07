package com.atelie.ecommerce.api.company;

import java.util.concurrent.TimeUnit;

import lombok.RequiredArgsConstructor;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.company.PublicCompanyProfileResponse;
import com.atelie.ecommerce.application.service.company.CompanyProfileService;

/**
 * Dados públicos da empresa para a loja (sem login).
 */
@RestController
@RequestMapping("/api/config/public/company")
@RequiredArgsConstructor
public class PublicCompanyProfileController {

	private final CompanyProfileService profileService;
	private final CompanyProfileApiMapper mapper;

	/**
	 * Devolve os dados públicos da empresa, com cache de 5 minutos.
	 *
	 * @return dados públicos
	 */
	@GetMapping
	public ResponseEntity<PublicCompanyProfileResponse> get() {
		return ResponseEntity.ok().cacheControl(CacheControl.maxAge(5, TimeUnit.MINUTES).cachePublic())
				.body(mapper.toPublic(profileService.current()));
	}
}

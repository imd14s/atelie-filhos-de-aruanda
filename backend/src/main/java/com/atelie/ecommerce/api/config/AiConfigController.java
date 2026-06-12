package com.atelie.ecommerce.api.config;

import java.util.List;
import java.util.stream.Collectors;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.config.AiConfigRequest;
import com.atelie.ecommerce.application.dto.config.AiConfigResponse;
import com.atelie.ecommerce.application.service.config.AiConfigService;
import com.atelie.ecommerce.domain.config.model.AiConfig;

@RestController
@RequestMapping("/api/configs/ai")
@org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
public class AiConfigController {

	private final AiConfigService aiConfigService;

	public AiConfigController(AiConfigService aiConfigService) {
		this.aiConfigService = aiConfigService;
	}

	@GetMapping
	public ResponseEntity<List<AiConfigResponse>> getAll() {
		List<AiConfigResponse> responses = aiConfigService.getAllConfigs().stream().map(this::toResponse)
				.collect(Collectors.toList());
		return ResponseEntity.ok(responses);
	}

	@GetMapping("/{nomeIa}")
	public ResponseEntity<AiConfigResponse> getByName(@PathVariable String nomeIa) {
		return aiConfigService.getConfigByName(nomeIa).map(this::toResponse).map(ResponseEntity::ok)
				.orElse(ResponseEntity.notFound().build());
	}

	@PostMapping
	public ResponseEntity<AiConfigResponse> saveConfig(@Valid @RequestBody AiConfigRequest request) {
		AiConfig domain = AiConfig.builder().id(request.getId()).nomeIa(request.getNomeIa())
				.prePrompt(request.getPrePrompt()).provider(request.getProvider()).projectId(request.getProjectId())
				.location(request.getLocation()).model(request.getModel())
				.blogPrePrompt(request.getBlogPrePrompt()).coverPrePrompt(request.getCoverPrePrompt())
				.imageModel(request.getImageModel()).build();
		// O Service Account JSON (segredo) é encriptado no service; nunca volta na resposta.
		AiConfig saved = aiConfigService.saveConfig(domain, request.getServiceAccountJson());
		return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(saved));
	}

	private AiConfigResponse toResponse(AiConfig domain) {
		if (domain == null)
			return null;
		AiConfigResponse response = AiConfigResponse.builder().id(domain.getId()).nomeIa(domain.getNomeIa())
				.prePrompt(domain.getPrePrompt()).createdAt(domain.getCreatedAt()).updatedAt(domain.getUpdatedAt())
				.build();
		response.setProvider(domain.getProvider());
		response.setProjectId(domain.getProjectId());
		response.setLocation(domain.getLocation());
		response.setModel(domain.getModel());
		response.setBlogPrePrompt(domain.getBlogPrePrompt());
		response.setCoverPrePrompt(domain.getCoverPrePrompt());
		response.setImageModel(domain.getImageModel());
		response.setServiceAccountConfigured(
				domain.getServiceAccountJsonEnc() != null && !domain.getServiceAccountJsonEnc().isBlank());
		return response;
	}
}

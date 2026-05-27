package com.atelie.ecommerce.application.service.media;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.media.model.MediaAsset;

/**
 * Serviço de Aplicação para Gestão de Mídia. Isola a lógica de negócio e
 * orquestração de armazenamento da camada de API. Segue Clean Architecture:
 * Depende da porta (Gateway) e não da implementação.
 */
@Service
public class MediaApplicationService {

	private final MediaGateway mediaGateway;
	private final SecurityValidator securityValidator;

	public MediaApplicationService(MediaGateway mediaGateway, SecurityValidator securityValidator) {
		this.mediaGateway = mediaGateway;
		this.securityValidator = securityValidator;
	}

	/**
	 * Realiza o upload de um arquivo para o provedor de armazenamento. Valida o
	 * filename contra XSS, SQL Injection, path traversal e null byte antes de
	 * encaminhar ao gateway. Espera um MultipartFile válido e retorna o
	 * MediaAsset persistido.
	 */
	public MediaAsset upload(MultipartFile file, String category, boolean isPublic) {
		String filename = file.getOriginalFilename();
		if (filename != null) {
			securityValidator.validateField("filename", filename, false, true, true);
		}
		try {
			return mediaGateway.upload(file.getBytes(), filename, file.getContentType(), isPublic);
		} catch (java.io.IOException exception) {
			throw new MediaStorageException("Erro ao processar bytes do arquivo: " + exception.getMessage(), exception);
		}
	}

	/** Recupera a URL de acesso a uma mídia pelo identificador. */
	public Optional<String> getUrl(Long mediaId) {
		return mediaGateway.getUrl(mediaId);
	}

	/**
	 * Deletes a media asset by its ID.
	 * Expects a valid existing media ID.
	 * Throws NotFoundException if no media is found for the given ID.
	 * Removes the asset from both storage provider and database.
	 *
	 * @param mediaId the ID of the media asset to delete
	 * @throws NotFoundException if no media asset exists with the given ID
	 */
	@Transactional
	public void delete(Long mediaId) {
		mediaGateway.findById(mediaId)
				.orElseThrow(() -> new NotFoundException("Media not found with id: " + mediaId));
		mediaGateway.delete(mediaId);
	}
}

package com.atelie.ecommerce.application.service.media;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.atelie.ecommerce.application.dto.media.MediaResponse;
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.media.model.MediaAsset;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductMediaRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity;

/**
 * Serviço de Aplicação para Gestão de Mídia. Isola a lógica de negócio e
 * orquestração de armazenamento da camada de API. Segue Clean Architecture:
 * Depende da porta (Gateway) e não da implementação.
 */
@Service
public class MediaApplicationService {

	private final MediaGateway mediaGateway;
	private final SecurityValidator securityValidator;
	private final JpaProductMediaRepository productMediaRepository;

	public MediaApplicationService(MediaGateway mediaGateway, SecurityValidator securityValidator,
			JpaProductMediaRepository productMediaRepository) {
		this.mediaGateway = mediaGateway;
		this.securityValidator = securityValidator;
		this.productMediaRepository = productMediaRepository;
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
		MediaAsset asset = mediaGateway.findById(mediaId)
				.orElseThrow(() -> new NotFoundException("Media not found with id: " + mediaId));
		// Remove a referência em product_media (url == storageKey) para a imagem sair
		// do produto; sem isso o asset/arquivo somem mas a linha continua apontando
		// para uma URL morta e a imagem reaparece quebrada.
		productMediaRepository.findByUrl(asset.getStorageKey()).ifPresent(productMediaRepository::delete);
		mediaGateway.delete(mediaId);
	}

	/**
	 * Sets a media asset as the cover image for its associated variant. Rejects
	 * videos and resets every sibling cover flag on the same variant before
	 * marking this one. Expects an existing media ID; returns the updated
	 * MediaResponse.
	 *
	 * @param mediaId the ID of the media asset to set as cover
	 * @throws NotFoundException if no media asset is found with the given ID
	 * @throws BusinessException if the media type is VIDEO (videos cannot be cover)
	 */
	@Transactional
	public MediaResponse setAsCover(Long mediaId) {
		MediaAsset asset = mediaGateway.findById(mediaId)
				.orElseThrow(() -> new NotFoundException("Media not found with id: " + mediaId));

		if ("VIDEO".equals(asset.getType())) {
			throw new BusinessException("Videos cannot be set as cover image");
		}

		Optional<ProductMediaEntity> productMediaOpt = productMediaRepository.findByUrl(asset.getStorageKey());

		productMediaOpt.ifPresent(productMedia -> {
			if (productMedia.getVariant() != null) {
				productMediaRepository.resetCoverByVariantId(productMedia.getVariant().getId());
			}
			productMedia.setIsCover(true);
			productMediaRepository.save(productMedia);
		});

		return new MediaResponse(
				String.valueOf(asset.getId()),
				asset.getStorageKey(),
				asset.getType(),
				asset.getOriginalFilename());
	}
}

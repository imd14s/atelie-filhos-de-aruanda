package com.atelie.ecommerce.application.service.media;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.atelie.ecommerce.application.dto.media.MediaResponse;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.media.model.MediaAsset;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductMediaRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity;

/**
 * Application Service for Media Management. Isolates business logic and
 * storage orchestration from the API layer. Follows Clean Architecture:
 * depends on the gateway port, not the implementation.
 */
@Service
public class MediaApplicationService {

	private final MediaGateway mediaGateway;

	private final JpaProductMediaRepository productMediaRepository;

	public MediaApplicationService(MediaGateway mediaGateway, JpaProductMediaRepository productMediaRepository) {
		this.mediaGateway = mediaGateway;
		this.productMediaRepository = productMediaRepository;
	}

	/**
	 * Uploads a file to the storage provider.
	 *
	 * @param file     the multipart file to upload
	 * @param category optional category for organization
	 * @param isPublic whether the file should be publicly accessible
	 * @return the persisted MediaAsset
	 * @throws IllegalArgumentException if the filename contains malicious patterns
	 * @throws MediaStorageException    if an IO error occurs reading file bytes
	 */
	public MediaAsset upload(MultipartFile file, String category, boolean isPublic) {
		String filename = file.getOriginalFilename();
		if (filename != null && (filename.contains("..") || filename.contains("%00") || filename.contains("\0"))) {
			throw new IllegalArgumentException("Nome de arquivo inválido ou malicioso");
		}
		try {
			return mediaGateway.upload(file.getBytes(), filename, file.getContentType(), isPublic);
		} catch (java.io.IOException exception) {
			throw new MediaStorageException("Erro ao processar bytes do arquivo: " + exception.getMessage(), exception);
		}
	}

	/**
	 * Retrieves the access URL for a media asset.
	 *
	 * @param mediaId the ID of the media asset
	 * @return an Optional containing the URL string, or empty if not found
	 */
	public Optional<String> getUrl(Long mediaId) {
		return mediaGateway.getUrl(mediaId);
	}

	/**
	 * Sets a media asset as the cover image for its associated variant.
	 * Finds the media asset by ID, validates it is not a VIDEO type,
	 * then updates the product_media cover flag for the linked variant.
	 * If the media is not linked to any variant, returns the media as-is.
	 *
	 * @param mediaId the ID of the media asset to set as cover
	 * @return a MediaResponse containing the updated media information
	 * @throws NotFoundException   if no media asset is found with the given ID
	 * @throws BusinessException   if the media type is VIDEO (videos cannot be cover)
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

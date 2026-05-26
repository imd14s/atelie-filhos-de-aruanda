package com.atelie.ecommerce.application.service.media;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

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

	public MediaApplicationService(MediaGateway mediaGateway) {
		this.mediaGateway = mediaGateway;
	}

	/** Realiza o upload de um arquivo para o provedor de armazenamento. */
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

/** Recupera a URL de acesso a uma mídia. */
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

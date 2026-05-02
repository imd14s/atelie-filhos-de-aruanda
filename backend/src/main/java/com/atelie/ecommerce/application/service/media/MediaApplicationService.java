package com.atelie.ecommerce.application.service.media;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.atelie.ecommerce.domain.exception.MediaStorageException;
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
}

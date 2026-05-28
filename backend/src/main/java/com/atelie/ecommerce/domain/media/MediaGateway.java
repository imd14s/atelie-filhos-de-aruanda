package com.atelie.ecommerce.domain.media;

import java.util.Optional;

import com.atelie.ecommerce.domain.media.model.MediaAsset;

/**
 * Gateway para operações de armazenamento de mídia. Abstrai a implementação
 * concreta (Cloudinary, S3, etc.) da camada de domínio.
 */
public interface MediaGateway {

	/**
	 * Realiza o upload de um arquivo para o storage.
	 *
	 * @param content
	 *            Conteúdo do arquivo em bytes.
	 * @param originalFilename
	 *            Nome original enviado.
	 * @param contentType
	 *            Tipo MIME (image/png, etc.)
	 * @param isPublic
	 *            Se a mídia é pública ou privada.
	 * @return O ativo de mídia persistido.
	 */
	MediaAsset upload(byte[] content, String originalFilename, String contentType, boolean isPublic);

	/** Busca os dados de um ativo de mídia pelo seu ID. */
 Optional<MediaAsset> findById(Long assetId);

 Optional<String> getUrl(long assetId);

 void delete(long assetId);

	void delete(String storageKey);

    byte[] getContent(long assetId);

    /** Remove mídias órfãs (media_assets sem referência em product_media ou review_media). */
    int cleanupOrphans();
}

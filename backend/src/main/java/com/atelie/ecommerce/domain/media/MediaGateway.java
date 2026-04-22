package com.atelie.ecommerce.domain.media;


import java.util.Optional;
import com.atelie.ecommerce.domain.media.model.MediaAsset;
/**
 * Gateway para operações de armazenamento de mídia.
 * Abstrai a implementação concreta (Cloudinary, S3, etc.) da camada de domínio.
 */
public interface MediaGateway {

    /**
     * Realiza o upload de um arquivo para o storage.
     * 
     * @param content Conteúdo do arquivo em bytes.
     * @param originalFilename Nome original enviado.
     * @param contentType Tipo MIME (image/png, etc.)
     * @param isPublic Se a mídia é pública ou privada.
     * @return O ativo de mídia persistido.
     */
    MediaAsset upload(byte[] content, String originalFilename, String contentType, boolean isPublic);

    /**
     * Busca os dados de um ativo de mídia pelo seu ID.
     */
    Optional<MediaAsset> findById(Long id);

    /**
     * Retorna a URL pública de acesso para a mídia.
     */
    Optional<String> getUrl(long id);

    /**
     * Remove uma mídia do storage físico e da persistência baseada na sua URL ou identificador.
     */
    void delete(String url);

    /**
     * Remove uma mídia pelo seu identificador único.
     */
    void delete(long id);

    /**
     * Retorna o conteúdo binário de um ativo de mídia.
     */
    byte[] getContent(long id);
}

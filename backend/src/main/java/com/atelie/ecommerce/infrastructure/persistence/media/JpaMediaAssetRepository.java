package com.atelie.ecommerce.infrastructure.persistence.media;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaMediaAssetRepository extends JpaRepository<MediaAssetEntity, Long> {
	Optional<MediaAssetEntity> findByStorageKey(String storageKey);

	/**
	 * Busca um asset pelo SUFIXO da storage_key (tipicamente {@code "/{filename}"}).
	 *
	 * <p>
	 * Usado pelo endpoint de mídia para localizar o arquivo pelo nome (UUID), que é
	 * a identidade real no disco, em vez de pela storage_key inteira. Assim o scheme
	 * (http/https) e o host gravados na storage_key deixam de afetar o lookup —
	 * trocar {@code STORAGE_LOCAL_BASE_URL} não quebra mais o serviço de imagens.
	 *
	 * <p>
	 * O filename é um UUID globalmente único, então o sufixo casa no máximo uma
	 * linha; {@code findFirst} evita exceção caso o histórico tenha gerado duplicata.
	 * O Spring Data escapa {@code %} e {@code _} do parâmetro, prevenindo injeção de
	 * wildcard no LIKE.
	 *
	 * @param suffix
	 *            o sufixo a casar (ex.: {@code "/abc123.webp"}).
	 * @return o asset cuja storage_key termina com o sufixo, se houver.
	 */
	Optional<MediaAssetEntity> findFirstByStorageKeyEndingWith(String suffix);
}

package com.atelie.ecommerce.domain.marketing.gateway;

import com.atelie.ecommerce.domain.marketing.model.NewsletterSubscriber;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

/**
 * Interface de Gateway para persistência e recuperação de Inscritos na Newsletter.
 * Segue os princípios da Clean Architecture.
 */
public interface NewsletterGateway {
    
    /**
     * Busca um inscrito pelo seu e-mail.
     * @param email E-mail do inscrito.
     * @return Optional contendo o inscrito se encontrado.
     */
    Optional<NewsletterSubscriber> findByEmail(String email);
    
    /**
     * Busca um inscrito pelo seu token de verificação.
     * @param token Token de verificação.
     * @return Optional contendo o inscrito se encontrado.
     */
    Optional<NewsletterSubscriber> findByVerificationToken(String token);
    
    /**
     * Retorna uma página de inscritos.
     * @param pageable Configuração de paginação.
     * @return Página de inscritos.
     */
    Page<NewsletterSubscriber> findAll(Pageable pageable);
    
    /**
     * Verifica se um inscrito existe pelo ID.
     * @param id UUID do inscrito.
     * @return true se existir.
     */
    boolean existsById(UUID id);
    
    /**
     * Remove um inscrito pelo ID.
     * @param id UUID do inscrito.
     */
    void deleteById(UUID id);
    
    /**
     * Salva ou atualiza um inscrito.
     * @param subscriber Modelo de domínio do inscrito.
     * @return O inscrito salvo.
     */
    NewsletterSubscriber save(NewsletterSubscriber subscriber);
    
    /**
     * Remove todos os inscritos (uso em testes).
     */
    void deleteAll();
    
    /**
     * Retorna o total de inscritos.
     * @return Total.
     */
    long count();

    /**
     * Retorna o total de inscritos com e-mail verificado.
     * @return Total verificado.
     */
    long countByEmailVerifiedTrue();

    /**
     * Busca a entidade de infraestrutura pelo e-mail (transição).
     */
    Optional<com.atelie.ecommerce.infrastructure.persistence.marketing.entity.NewsletterSubscriberEntity> findEntityByEmail(String email);

    /**
     * Busca a entidade de infraestrutura pelo token (transição).
     */
    Optional<com.atelie.ecommerce.infrastructure.persistence.marketing.entity.NewsletterSubscriberEntity> findEntityByVerificationToken(String token);

    /**
     * Salva a entidade de infraestrutura (transição).
     */
    com.atelie.ecommerce.infrastructure.persistence.marketing.entity.NewsletterSubscriberEntity save(com.atelie.ecommerce.infrastructure.persistence.marketing.entity.NewsletterSubscriberEntity entity);
}

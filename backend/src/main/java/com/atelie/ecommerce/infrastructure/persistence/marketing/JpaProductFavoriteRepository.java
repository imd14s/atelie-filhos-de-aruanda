package com.atelie.ecommerce.infrastructure.persistence.marketing;

import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductFavoriteEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.stereotype.Repository;
import com.atelie.ecommerce.application.dto.marketing.FavoriteRankingDTO;
import java.util.List;
import java.util.UUID;

@Repository
public interface JpaProductFavoriteRepository
                extends JpaRepository<ProductFavoriteEntity, ProductFavoriteEntity.FavoriteId> {
@EntityGraph(attributePaths = {"product", "product.media", "user"})
        List<ProductFavoriteEntity> findDistinctByUserId(UUID userId);

        List<ProductFavoriteEntity> findByProductId(UUID productId);

        void deleteByUserId(UUID userId);

        @Query("SELECT new com.atelie.ecommerce.application.dto.marketing.FavoriteRankingDTO(" +
                        "p.id, pv.name, '', pv.price, COUNT(f)) " +
                        "FROM ProductFavoriteEntity f " +
                        "JOIN f.product p " +
                        "JOIN p.variants pv ON pv.id = f.id.variantId " +
                        "GROUP BY p.id, pv.name, pv.price " +
                        "ORDER BY COUNT(f) DESC")
        List<FavoriteRankingDTO> findFavoriteRanking();
}

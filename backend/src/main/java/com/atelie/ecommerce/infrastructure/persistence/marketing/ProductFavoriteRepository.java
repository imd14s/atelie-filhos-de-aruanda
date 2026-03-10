package com.atelie.ecommerce.infrastructure.persistence.marketing;

import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductFavoriteEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.stereotype.Repository;
import com.atelie.ecommerce.api.marketing.dto.FavoriteRankingDTO;
import java.util.List;
import java.util.UUID;

@Repository
public interface ProductFavoriteRepository
                extends JpaRepository<ProductFavoriteEntity, ProductFavoriteEntity.FavoriteId> {
@EntityGraph(attributePaths = {"product", "product.images", "user"})
        List<ProductFavoriteEntity> findDistinctByUserId(UUID userId);

        List<ProductFavoriteEntity> findByProductId(UUID productId);

        void deleteByUserId(UUID userId);

        @Query("SELECT new com.atelie.ecommerce.api.marketing.dto.FavoriteRankingDTO(" +
                        "p.id, p.name, p.imageUrl, p.price, COUNT(f)) " +
                        "FROM ProductFavoriteEntity f JOIN f.product p " +
                        "GROUP BY p.id, p.name, p.imageUrl, p.price " +
                        "ORDER BY COUNT(f) DESC")
        List<FavoriteRankingDTO> findFavoriteRanking();
}

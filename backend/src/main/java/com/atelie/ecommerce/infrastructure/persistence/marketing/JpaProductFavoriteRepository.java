package com.atelie.ecommerce.infrastructure.persistence.marketing;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.application.dto.marketing.FavoriteRankingDTO;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductFavoriteEntity;

@Repository
public interface JpaProductFavoriteRepository
		extends
			JpaRepository<ProductFavoriteEntity, ProductFavoriteEntity.FavoriteId> {
	@EntityGraph(attributePaths = {"product", "product.media", "user"})
	@Query("SELECT f FROM ProductFavoriteEntity f WHERE f.user.id = :userId")
	List<ProductFavoriteEntity> findDistinctByUserId(@org.springframework.data.repository.query.Param("userId") UUID userId);

	@Query("SELECT f FROM ProductFavoriteEntity f WHERE f.product.id = :productId")
	List<ProductFavoriteEntity> findByProductId(@org.springframework.data.repository.query.Param("productId") UUID productId);

	@org.springframework.data.jpa.repository.Modifying
	@org.springframework.data.jpa.repository.Query("DELETE FROM ProductFavoriteEntity f WHERE f.user.id = :userId")
	void deleteByUserId(@org.springframework.data.repository.query.Param("userId") UUID userId);

	@Query("SELECT new com.atelie.ecommerce.application.dto.marketing.FavoriteRankingDTO("
			+ "p.id, pv.name, '', pv.price, COUNT(f)) " + "FROM ProductFavoriteEntity f " + "JOIN f.product p "
			+ "JOIN p.variants pv ON pv.id = f.id.variantId " + "GROUP BY p.id, pv.name, pv.price "
			+ "ORDER BY COUNT(f) DESC")
	List<FavoriteRankingDTO> findFavoriteRanking();
}

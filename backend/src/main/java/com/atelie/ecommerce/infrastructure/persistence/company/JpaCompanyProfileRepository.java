package com.atelie.ecommerce.infrastructure.persistence.company;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.atelie.ecommerce.infrastructure.persistence.company.entity.CompanyProfileEntity;

/**
 * Repositório JPA do cadastro da empresa.
 */
public interface JpaCompanyProfileRepository extends JpaRepository<CompanyProfileEntity, UUID> {

	/**
	 * Busca a linha única (a mais antiga, caso existam duplicadas por engano).
	 *
	 * @return cadastro, se existir
	 */
	Optional<CompanyProfileEntity> findFirstByOrderByCreatedAtAsc();
}

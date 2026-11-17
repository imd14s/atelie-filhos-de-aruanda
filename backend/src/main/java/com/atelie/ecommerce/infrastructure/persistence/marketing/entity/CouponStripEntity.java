package com.atelie.ecommerce.infrastructure.persistence.marketing.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

/**
 * Entidade JPA da tabela {@code coupon_strip}, que guarda a configuracao da
 * faixa de cupom exibida no topo da loja (ligada/desligada e cupom escolhido).
 */
@Entity
@Table(name = "coupon_strip")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CouponStripEntity {

	@Id
	@Column(name = "id")
	private UUID id;

	@Column(name = "enabled", nullable = false)
	private Boolean enabled;

	@Column(name = "coupon_id")
	private UUID couponId;

	@Column(name = "created_at", updatable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	@PrePersist
	protected void onPrePersist() {
		if (id == null) {
			id = UUID.randomUUID();
		}
		if (createdAt == null) {
			createdAt = LocalDateTime.now();
		}
		if (updatedAt == null) {
			updatedAt = LocalDateTime.now();
		}
		if (enabled == null) {
			enabled = false;
		}
	}

	@PreUpdate
	protected void onPreUpdate() {
		updatedAt = LocalDateTime.now();
	}
}

package com.atelie.ecommerce.infrastructure.persistence.marketing.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "abandoned_cart_configs")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AbandonedCartConfigEntity {

@Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID abandonedConfigId;

	private Boolean enabled;

	@Builder.Default
	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "triggers")
	private List<Map<String, Object>> triggers = new ArrayList<>();

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "metadata")
	private Map<String, Object> metadata;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	@PrePersist
	protected void onCreate() {
		if (updatedAt == null)
			updatedAt = LocalDateTime.now();
		if (enabled == null)
			enabled = false;
	}

	@PreUpdate
	protected void onUpdate() {
		updatedAt = LocalDateTime.now();
	}
}

package com.atelie.ecommerce.infrastructure.persistence.payment.entity;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "payment_providers")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentProviderEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID providerId;

	private String title;

	private Boolean enabled;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(columnDefinition = "jsonb")
	private Map<String, Object> installments;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

    public UUID getId() {
        return providerId;
    }

    public void setId(UUID providerId) {
        this.providerId = providerId;
    }

	public String getName() {
		return title;
	}

	public void setName(String name) {
		this.title = name;
	}

	public Boolean getEnabled() {
		return enabled;
	}

	public void setEnabled(Boolean enabled) {
		this.enabled = enabled;
	}

	public Map<String, Object> getInstallments() {
		return installments;
	}

	public void setInstallments(Map<String, Object> installments) {
		this.installments = installments;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}
}

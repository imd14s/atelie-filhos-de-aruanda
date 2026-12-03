package com.atelie.ecommerce.infrastructure.persistence.finance.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

/**
 * Entidade JPA de despesa operacional.
 */
@Entity
@Table(name = "expenses")
public class ExpenseEntity {

	@Id
	@Column(name = "id")
	private UUID expenseId;

	@Column(name = "expense_date", nullable = false)
	private LocalDate expenseDate;

	@Column(name = "reason", nullable = false, length = 200)
	private String reason;

	@ManyToOne(fetch = FetchType.EAGER, optional = false)
	@JoinColumn(name = "origin_id", nullable = false)
	private SalesOriginEntity origin;

	@Column(name = "amount", nullable = false)
	private BigDecimal amount;

	@Column(name = "notes", length = 500)
	private String notes;

	@Column(name = "created_by", length = 64)
	private String createdBy;

	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	/**
	 * Preenche identificador e datas antes da primeira gravação.
	 */
	@PrePersist
	protected void onCreate() {
		LocalDateTime currentTime = LocalDateTime.now();
		if (expenseId == null) {
			expenseId = UUID.randomUUID();
		}
		if (createdAt == null) {
			createdAt = currentTime;
		}
		updatedAt = currentTime;
	}

	/**
	 * Atualiza a data de modificação antes de cada gravação.
	 */
	@PreUpdate
	protected void onUpdate() {
		updatedAt = LocalDateTime.now();
	}

	public UUID getExpenseId() {
		return expenseId;
	}

	public void setExpenseId(UUID expenseId) {
		this.expenseId = expenseId;
	}

	public LocalDate getExpenseDate() {
		return expenseDate;
	}

	public void setExpenseDate(LocalDate expenseDate) {
		this.expenseDate = expenseDate;
	}

	public String getReason() {
		return reason;
	}

	public void setReason(String reason) {
		this.reason = reason;
	}

	public SalesOriginEntity getOrigin() {
		return origin;
	}

	public void setOrigin(SalesOriginEntity origin) {
		this.origin = origin;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public String getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(String createdBy) {
		this.createdBy = createdBy;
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

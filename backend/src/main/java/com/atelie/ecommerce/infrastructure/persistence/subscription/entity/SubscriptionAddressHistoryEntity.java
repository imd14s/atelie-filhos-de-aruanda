package com.atelie.ecommerce.infrastructure.persistence.subscription.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "subscription_address_history")
public class SubscriptionAddressHistoryEntity {

	@Id
	@Column(name = "id")
	private UUID id;

	@Column(name = "subscription_id", nullable = false)
	private UUID subscriptionId;

	@Column(name = "address_id", nullable = false)
	private UUID addressId;

	@Column(name = "cep", nullable = false)
	private String cep;

	@Column(name = "street")
	private String street;

	@Column(name = "city")
	private String city;

	@Column(name = "state")
	private String state;

	@Column(name = "used_at", nullable = false)
	private LocalDateTime usedAt;

	@Column(name = "is_current")
	private Boolean isCurrent;

	public SubscriptionAddressHistoryEntity() {
	}

	public SubscriptionAddressHistoryEntity(UUID id, UUID subscriptionId, UUID addressId, String cep, String street,
			String city, String state, LocalDateTime usedAt, Boolean isCurrent) {
		this.id = id;
		this.subscriptionId = subscriptionId;
		this.addressId = addressId;
		this.cep = cep;
		this.street = street;
		this.city = city;
		this.state = state;
		this.usedAt = usedAt;
		this.isCurrent = isCurrent;
	}

	@PrePersist
	protected void onCreate() {
		if (id == null)
			id = UUID.randomUUID();
		if (usedAt == null)
			usedAt = LocalDateTime.now();
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public UUID getSubscriptionId() {
		return subscriptionId;
	}

	public void setSubscriptionId(UUID subscriptionId) {
		this.subscriptionId = subscriptionId;
	}

	public UUID getAddressId() {
		return addressId;
	}

	public void setAddressId(UUID addressId) {
		this.addressId = addressId;
	}

	public String getCep() {
		return cep;
	}

	public void setCep(String cep) {
		this.cep = cep;
	}

	public String getStreet() {
		return street;
	}

	public void setStreet(String street) {
		this.street = street;
	}

	public String getCity() {
		return city;
	}

	public void setCity(String city) {
		this.city = city;
	}

	public String getState() {
		return state;
	}

	public void setState(String state) {
		this.state = state;
	}

	public LocalDateTime getUsedAt() {
		return usedAt;
	}

	public void setUsedAt(LocalDateTime usedAt) {
		this.usedAt = usedAt;
	}

	public Boolean getIsCurrent() {
		return isCurrent;
	}

	public void setIsCurrent(Boolean isCurrent) {
		this.isCurrent = isCurrent;
	}

	public static SubscriptionAddressHistoryEntityBuilder builder() {
		return new SubscriptionAddressHistoryEntityBuilder();
	}

	public static class SubscriptionAddressHistoryEntityBuilder {
		private UUID id;
		private UUID subscriptionId;
		private UUID addressId;
		private String cep;
		private String street;
		private String city;
		private String state;
		private LocalDateTime usedAt;
		private Boolean isCurrent;

		public SubscriptionAddressHistoryEntityBuilder id(UUID id) {
			this.id = id;
			return this;
		}

		public SubscriptionAddressHistoryEntityBuilder subscriptionId(UUID subscriptionId) {
			this.subscriptionId = subscriptionId;
			return this;
		}

		public SubscriptionAddressHistoryEntityBuilder addressId(UUID addressId) {
			this.addressId = addressId;
			return this;
		}

		public SubscriptionAddressHistoryEntityBuilder cep(String cep) {
			this.cep = cep;
			return this;
		}

		public SubscriptionAddressHistoryEntityBuilder street(String street) {
			this.street = street;
			return this;
		}

		public SubscriptionAddressHistoryEntityBuilder city(String city) {
			this.city = city;
			return this;
		}

		public SubscriptionAddressHistoryEntityBuilder state(String state) {
			this.state = state;
			return this;
		}

		public SubscriptionAddressHistoryEntityBuilder usedAt(LocalDateTime usedAt) {
			this.usedAt = usedAt;
			return this;
		}

		public SubscriptionAddressHistoryEntityBuilder isCurrent(Boolean isCurrent) {
			this.isCurrent = isCurrent;
			return this;
		}

		public SubscriptionAddressHistoryEntity build() {
			return new SubscriptionAddressHistoryEntity(id, subscriptionId, addressId, cep, street, city, state, usedAt,
					isCurrent);
		}
	}
}

package com.atelie.ecommerce.domain.common.event;

import java.util.UUID;

import org.springframework.context.ApplicationEvent;

public class UserAddressChangedEvent extends ApplicationEvent {

 private final UUID userId;
 private final UUID addressId;
 private final String zipCode;

 public UserAddressChangedEvent(Object source, UUID userId, UUID addressId, String zipCode) {
  super(source);
  this.userId = userId;
  this.addressId = addressId;
  this.zipCode = zipCode;
 }

	public UUID getUserId() {
		return userId;
	}

	public UUID getAddressId() {
		return addressId;
	}

 public String getCep() {
  return zipCode;
 }
}

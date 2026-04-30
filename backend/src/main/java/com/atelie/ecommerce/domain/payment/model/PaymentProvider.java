package com.atelie.ecommerce.domain.payment.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentProvider {
private UUID id;
private String name;
private boolean enabled;
private InstallmentConfig installments;
private LocalDateTime createdAt;
private LocalDateTime updatedAt;

public String getTitle() { return name; }
public void setTitle(String title) { this.name = title; }

    

}

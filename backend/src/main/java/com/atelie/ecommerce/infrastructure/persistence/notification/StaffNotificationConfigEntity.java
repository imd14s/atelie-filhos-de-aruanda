package com.atelie.ecommerce.infrastructure.persistence.notification;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.persistence.*;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;

@Entity
@Table(name = "staff_notification_configs", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id",
		"event_type"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaffNotificationConfigEntity {

    @Id
    @Column(name = "id")
    private UUID configId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id", nullable = false)
	private UserEntity user;

	@Enumerated(EnumType.STRING)
	@Column(name = "event_type", nullable = false)
	private StaffNotificationType eventType;

	private boolean enabled;

	@CreationTimestamp
	@Column(name = "created_at", updatable = false)
	private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // Compatibility getters/setters
    public UUID getId() {
        return configId;
    }

    public void setId(UUID configId) {
        this.configId = configId;
    }
}

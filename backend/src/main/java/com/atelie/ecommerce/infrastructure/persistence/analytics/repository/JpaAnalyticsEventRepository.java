package com.atelie.ecommerce.infrastructure.persistence.analytics.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.analytics.entity.AnalyticsEventEntity;

@Repository
public interface JpaAnalyticsEventRepository extends JpaRepository<AnalyticsEventEntity, UUID> {

    List<AnalyticsEventEntity> findByCreatedAtAfter(LocalDateTime date);

    long countByEventTypeAndCreatedAtAfter(String eventType, LocalDateTime date);

    @Query("SELECT e.eventType, COUNT(e) FROM AnalyticsEventEntity e WHERE e.createdAt > ?1 GROUP BY e.eventType")
    List<Object[]> countEventsByTypeAfter(LocalDateTime date);

    @Query("SELECT e.deviceType, COUNT(e) FROM AnalyticsEventEntity e WHERE e.createdAt > ?1 GROUP BY e.deviceType")
    List<Object[]> countEventsByDeviceAfter(LocalDateTime date);

    @Query("SELECT e.country, e.state, COUNT(e) FROM AnalyticsEventEntity e WHERE e.createdAt > ?1 GROUP BY e.country, e.state")
    List<Object[]> countEventsByLocationAfter(LocalDateTime date);
}

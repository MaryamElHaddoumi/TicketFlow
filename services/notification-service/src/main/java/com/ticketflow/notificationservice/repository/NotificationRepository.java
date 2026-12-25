package com.ticketflow.notificationservice.repository;

import com.ticketflow.notificationservice.entity.NotificationRecord;
import com.ticketflow.notificationservice.enums.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<NotificationRecord, Long> {

    Optional<NotificationRecord> findByDeduplicationKey(String deduplicationKey);

    boolean existsByDeduplicationKey(String deduplicationKey);

    List<NotificationRecord> findAllByOrderByCreatedAtDesc();

    List<NotificationRecord> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<NotificationRecord> findByStatusOrderByCreatedAtDesc(NotificationStatus status);

    List<NotificationRecord> findByEventTypeOrderByCreatedAtDesc(String eventType);

    long countByStatus(NotificationStatus status);
}

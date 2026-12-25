package com.ticketflow.notificationservice.service;

import com.ticketflow.notificationservice.adapter.NotificationChannelAdapter;
import com.ticketflow.notificationservice.config.NotificationProperties;
import com.ticketflow.notificationservice.dto.NotificationRequestDto;
import com.ticketflow.notificationservice.dto.NotificationResponseDto;
import com.ticketflow.notificationservice.dto.NotificationStatsDto;
import com.ticketflow.notificationservice.entity.NotificationPreference;
import com.ticketflow.notificationservice.entity.NotificationRecord;
import com.ticketflow.notificationservice.enums.NotificationCategory;
import com.ticketflow.notificationservice.enums.NotificationChannel;
import com.ticketflow.notificationservice.enums.NotificationStatus;
import com.ticketflow.notificationservice.exception.NotificationNotFoundException;
import com.ticketflow.notificationservice.repository.NotificationRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationPreferenceService preferenceService;
    private final NotificationProperties properties;
    private final Map<NotificationChannel, NotificationChannelAdapter> adapters;

    public NotificationService(
            NotificationRepository notificationRepository,
            NotificationPreferenceService preferenceService,
            NotificationProperties properties,
            List<NotificationChannelAdapter> adapterList) {
        this.notificationRepository = notificationRepository;
        this.preferenceService = preferenceService;
        this.properties = properties;
        this.adapters = new EnumMap<>(NotificationChannel.class);
        for (NotificationChannelAdapter adapter : adapterList) {
            this.adapters.put(adapter.channel(), adapter);
        }
    }

    /**
     * Backward-compatible helper for simple console/default notification dispatch.
     */
    @Transactional
    public NotificationResponseDto send(String recipient, String subject, String body) {
        return dispatch(NotificationRequestDto.builder()
                .eventType("MANUAL_NOTIFICATION")
                .recipient(recipient)
                .subject(subject)
                .body(body)
                .channel(properties.getDefaultChannel())
                .category(NotificationCategory.TRANSACTIONAL)
                .build());
    }

    /**
     * Processes a notification idempotently, enforcing user preferences, bounded retries,
     * and non-blocking channel failure tracking (FR-014, Cahier §3.8 & §7.3).
     */
    @Transactional
    public NotificationResponseDto dispatch(NotificationRequestDto request) {
        String dedupKey = resolveDeduplicationKey(request);

        var existing = notificationRepository.findByDeduplicationKey(dedupKey);
        if (existing.isPresent()) {
            log.info("Duplicate notification ignored: deduplicationKey={} eventType={}",
                    dedupKey, request.getEventType());
            return toDto(existing.get());
        }

        NotificationChannel channel = request.getChannel() != null
                ? request.getChannel()
                : properties.getDefaultChannel();
        NotificationCategory category = request.getCategory() != null
                ? request.getCategory()
                : NotificationCategory.TRANSACTIONAL;

        NotificationPreference pref = preferenceService.findByUserId(request.getUserId()).orElse(null);
        String recipient = preferenceService.resolveRecipient(
                request.getUserId(), channel, request.getRecipient(), pref);

        NotificationRecord record = NotificationRecord.builder()
                .deduplicationKey(dedupKey)
                .eventId(request.getEventId())
                .eventType(request.getEventType())
                .aggregateId(request.getAggregateId())
                .correlationId(request.getCorrelationId())
                .userId(request.getUserId())
                .recipient(recipient)
                .channel(channel)
                .category(category)
                .subject(request.getSubject())
                .body(request.getBody())
                .status(NotificationStatus.PENDING)
                .attemptCount(0)
                .maxAttempts(Math.max(1, properties.getMaxAttempts()))
                .build();

        if (!preferenceService.isAllowed(pref, channel, category)) {
            record.setStatus(NotificationStatus.SKIPPED_PREFERENCE);
            record.setLastError("Skipped due to user notification preferences or unsubscribe");
            log.info("Notification skipped by preference: userId={} channel={} category={} eventType={}",
                    request.getUserId(), channel, category, request.getEventType());
            return toDto(notificationRepository.save(record));
        }

        deliverWithRetry(record);
        return toDto(notificationRepository.save(record));
    }

    /**
     * Retries a failed or dead-lettered notification manually.
     */
    @Transactional
    public NotificationResponseDto retry(Long id) {
        NotificationRecord record = notificationRepository.findById(id)
                .orElseThrow(() -> new NotificationNotFoundException("Notification not found: " + id));

        if (record.getStatus() == NotificationStatus.SENT) {
            return toDto(record);
        }

        deliverWithRetry(record);
        return toDto(notificationRepository.save(record));
    }

    @Transactional(readOnly = true)
    public NotificationResponseDto getById(Long id) {
        return notificationRepository.findById(id)
                .map(this::toDto)
                .orElseThrow(() -> new NotificationNotFoundException("Notification not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<NotificationResponseDto> list(Long userId, NotificationStatus status, String eventType) {
        List<NotificationRecord> records;
        if (userId != null) {
            records = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        } else if (status != null) {
            records = notificationRepository.findByStatusOrderByCreatedAtDesc(status);
        } else if (eventType != null && !eventType.isBlank()) {
            records = notificationRepository.findByEventTypeOrderByCreatedAtDesc(eventType);
        } else {
            records = notificationRepository.findAllByOrderByCreatedAtDesc();
        }

        return records.stream()
                .filter(r -> status == null || r.getStatus() == status)
                .filter(r -> eventType == null || eventType.isBlank() || eventType.equalsIgnoreCase(r.getEventType()))
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public NotificationStatsDto getStats() {
        return NotificationStatsDto.builder()
                .total(notificationRepository.count())
                .sent(notificationRepository.countByStatus(NotificationStatus.SENT))
                .failed(notificationRepository.countByStatus(NotificationStatus.FAILED))
                .skippedPreference(notificationRepository.countByStatus(NotificationStatus.SKIPPED_PREFERENCE))
                .deadLetter(notificationRepository.countByStatus(NotificationStatus.DEAD_LETTER))
                .pending(notificationRepository.countByStatus(NotificationStatus.PENDING))
                .build();
    }

    private void deliverWithRetry(NotificationRecord record) {
        NotificationChannelAdapter adapter = adapters.get(record.getChannel());
        if (adapter == null) {
            record.setStatus(NotificationStatus.DEAD_LETTER);
            record.setLastError("No adapter configured for channel: " + record.getChannel());
            log.error("No adapter for channel={} eventType={} dedup={}",
                    record.getChannel(), record.getEventType(), record.getDeduplicationKey());
            return;
        }

        int attemptsLeft = Math.max(1, record.getMaxAttempts() - record.getAttemptCount());
        if (record.getStatus() == NotificationStatus.DEAD_LETTER || record.getStatus() == NotificationStatus.FAILED) {
            attemptsLeft = 1; // manual retry does one explicit attempt
        }

        for (int i = 0; i < attemptsLeft; i++) {
            record.setAttemptCount(record.getAttemptCount() + 1);
            try {
                adapter.send(record);
                record.setStatus(NotificationStatus.SENT);
                record.setSentAt(LocalDateTime.now());
                record.setLastError(null);
                return;
            } catch (Exception e) {
                String error = truncate(e.getMessage(), 1000);
                record.setLastError(error);
                log.warn("Notification attempt {}/{} failed: channel={} dedup={} error={}",
                        record.getAttemptCount(), record.getMaxAttempts(),
                        record.getChannel(), record.getDeduplicationKey(), error);
            }
        }

        if (record.getAttemptCount() >= record.getMaxAttempts()) {
            record.setStatus(NotificationStatus.DEAD_LETTER);
        } else {
            record.setStatus(NotificationStatus.FAILED);
        }
    }

    private String resolveDeduplicationKey(NotificationRequestDto request) {
        if (request.getDeduplicationKey() != null && !request.getDeduplicationKey().isBlank()) {
            return request.getDeduplicationKey().trim();
        }
        if (request.getEventId() != null && !request.getEventId().isBlank()) {
            String channel = request.getChannel() != null
                    ? request.getChannel().name()
                    : properties.getDefaultChannel().name();
            return request.getEventId().trim() + ":" + channel;
        }
        return UUID.randomUUID().toString();
    }

    private String truncate(String value, int max) {
        if (value == null) return "Unknown error";
        return value.length() > max ? value.substring(0, max) : value;
    }

    private NotificationResponseDto toDto(NotificationRecord r) {
        return NotificationResponseDto.builder()
                .id(r.getId())
                .deduplicationKey(r.getDeduplicationKey())
                .eventId(r.getEventId())
                .eventType(r.getEventType())
                .aggregateId(r.getAggregateId())
                .correlationId(r.getCorrelationId())
                .userId(r.getUserId())
                .recipient(r.getRecipient())
                .channel(r.getChannel())
                .category(r.getCategory())
                .subject(r.getSubject())
                .body(r.getBody())
                .status(r.getStatus())
                .attemptCount(r.getAttemptCount())
                .maxAttempts(r.getMaxAttempts())
                .lastError(r.getLastError())
                .sentAt(r.getSentAt())
                .createdAt(r.getCreatedAt())
                .updatedAt(r.getUpdatedAt())
                .build();
    }
}

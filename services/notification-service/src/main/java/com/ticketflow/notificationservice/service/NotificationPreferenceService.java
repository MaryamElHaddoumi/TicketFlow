package com.ticketflow.notificationservice.service;

import com.ticketflow.notificationservice.dto.NotificationPreferenceDto;
import com.ticketflow.notificationservice.entity.NotificationPreference;
import com.ticketflow.notificationservice.enums.NotificationCategory;
import com.ticketflow.notificationservice.enums.NotificationChannel;
import com.ticketflow.notificationservice.repository.NotificationPreferenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class NotificationPreferenceService {

    private final NotificationPreferenceRepository preferenceRepository;

    @Transactional(readOnly = true)
    public Optional<NotificationPreference> findByUserId(Long userId) {
        if (userId == null) {
            return Optional.empty();
        }
        return preferenceRepository.findByUserId(userId);
    }

    @Transactional(readOnly = true)
    public NotificationPreferenceDto getOrDefault(Long userId) {
        return preferenceRepository.findByUserId(userId)
                .map(this::toDto)
                .orElseGet(() -> NotificationPreferenceDto.builder()
                        .userId(userId)
                        .emailEnabled(true)
                        .telegramEnabled(false)
                        .transactionalEnabled(true)
                        .informativeEnabled(true)
                        .marketingEnabled(false)
                        .unsubscribed(false)
                        .build());
    }

    @Transactional
    public NotificationPreferenceDto upsert(Long userId, NotificationPreferenceDto dto) {
        NotificationPreference pref = preferenceRepository.findByUserId(userId)
                .orElseGet(() -> NotificationPreference.builder().userId(userId).build());

        if (dto.getEmail() != null) pref.setEmail(dto.getEmail());
        if (dto.getTelegramChatId() != null) pref.setTelegramChatId(dto.getTelegramChatId());
        if (dto.getEmailEnabled() != null) pref.setEmailEnabled(dto.getEmailEnabled());
        if (dto.getTelegramEnabled() != null) pref.setTelegramEnabled(dto.getTelegramEnabled());
        if (dto.getTransactionalEnabled() != null) pref.setTransactionalEnabled(dto.getTransactionalEnabled());
        if (dto.getInformativeEnabled() != null) pref.setInformativeEnabled(dto.getInformativeEnabled());
        if (dto.getMarketingEnabled() != null) pref.setMarketingEnabled(dto.getMarketingEnabled());
        if (dto.getUnsubscribed() != null) pref.setUnsubscribed(dto.getUnsubscribed());

        return toDto(preferenceRepository.save(pref));
    }

    @Transactional
    public NotificationPreferenceDto unsubscribe(Long userId) {
        NotificationPreference pref = preferenceRepository.findByUserId(userId)
                .orElseGet(() -> NotificationPreference.builder().userId(userId).build());

        pref.setUnsubscribed(true);
        pref.setInformativeEnabled(false);
        pref.setMarketingEnabled(false);
        return toDto(preferenceRepository.save(pref));
    }

    /**
     * Checks whether a notification is allowed by the user's preferences (FR-014).
     * Transactional notifications bypass global unsubscribe only if explicitly kept enabled;
     * informative and marketing notifications always respect unsubscribe and category flags.
     */
    public boolean isAllowed(
            NotificationPreference pref,
            NotificationChannel channel,
            NotificationCategory category) {

        if (pref == null) {
            return true;
        }

        if (category == NotificationCategory.TRANSACTIONAL) {
            if (!pref.isTransactionalEnabled()) {
                return false;
            }
        } else if (pref.isUnsubscribed()) {
            return false;
        } else if (category == NotificationCategory.INFORMATIVE && !pref.isInformativeEnabled()) {
            return false;
        } else if (category == NotificationCategory.MARKETING && !pref.isMarketingEnabled()) {
            return false;
        }

        return switch (channel) {
            case EMAIL -> pref.isEmailEnabled();
            case TELEGRAM -> pref.isTelegramEnabled();
            case CONSOLE -> true;
        };
    }

    public String resolveRecipient(
            Long userId,
            NotificationChannel channel,
            String requestedRecipient,
            NotificationPreference pref) {

        if (requestedRecipient != null && !requestedRecipient.isBlank()) {
            return requestedRecipient;
        }
        if (pref != null) {
            if (channel == NotificationChannel.EMAIL && pref.getEmail() != null && !pref.getEmail().isBlank()) {
                return pref.getEmail();
            }
            if (channel == NotificationChannel.TELEGRAM
                    && pref.getTelegramChatId() != null
                    && !pref.getTelegramChatId().isBlank()) {
                return pref.getTelegramChatId();
            }
            if (pref.getEmail() != null && !pref.getEmail().isBlank()) {
                return pref.getEmail();
            }
        }
        return userId != null ? "user-" + userId + "@ticketflow.local" : "system@ticketflow.local";
    }

    private NotificationPreferenceDto toDto(NotificationPreference pref) {
        return NotificationPreferenceDto.builder()
                .userId(pref.getUserId())
                .email(pref.getEmail())
                .telegramChatId(pref.getTelegramChatId())
                .emailEnabled(pref.isEmailEnabled())
                .telegramEnabled(pref.isTelegramEnabled())
                .transactionalEnabled(pref.isTransactionalEnabled())
                .informativeEnabled(pref.isInformativeEnabled())
                .marketingEnabled(pref.isMarketingEnabled())
                .unsubscribed(pref.isUnsubscribed())
                .build();
    }
}

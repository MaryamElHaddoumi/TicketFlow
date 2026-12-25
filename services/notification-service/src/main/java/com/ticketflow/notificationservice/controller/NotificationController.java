package com.ticketflow.notificationservice.controller;

import com.ticketflow.notificationservice.dto.*;
import com.ticketflow.notificationservice.enums.NotificationStatus;
import com.ticketflow.notificationservice.service.NotificationPreferenceService;
import com.ticketflow.notificationservice.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/notifications", "/api/v1/notifications"})
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Notification history, retry, operational stats, and user preferences")
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationPreferenceService preferenceService;

    @Operation(summary = "Dispatch a notification request (idempotent by deduplicationKey/eventId)")
    @PostMapping
    public ResponseEntity<NotificationResponseDto> sendNotification(
            @Valid @RequestBody NotificationRequestDto request) {
        return ResponseEntity.ok(notificationService.dispatch(request));
    }

    @Operation(summary = "List notifications with optional filters")
    @GetMapping
    public ResponseEntity<List<NotificationResponseDto>> listNotifications(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) NotificationStatus status,
            @RequestParam(required = false) String eventType) {
        return ResponseEntity.ok(notificationService.list(userId, status, eventType));
    }

    @Operation(summary = "Get notification operational counters")
    @GetMapping("/stats")
    public ResponseEntity<NotificationStatsDto> getStats() {
        return ResponseEntity.ok(notificationService.getStats());
    }

    @Operation(summary = "Get a notification record by ID")
    @GetMapping("/{id}")
    public ResponseEntity<NotificationResponseDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(notificationService.getById(id));
    }

    @Operation(summary = "Retry delivery of a failed or dead-lettered notification")
    @PostMapping("/{id}/retry")
    public ResponseEntity<NotificationResponseDto> retry(@PathVariable Long id) {
        return ResponseEntity.ok(notificationService.retry(id));
    }

    @Operation(summary = "Get notification preferences for a user")
    @GetMapping("/preferences/{userId}")
    public ResponseEntity<NotificationPreferenceDto> getPreferences(@PathVariable Long userId) {
        return ResponseEntity.ok(preferenceService.getOrDefault(userId));
    }

    @Operation(summary = "Create or update notification preferences for a user")
    @PutMapping("/preferences/{userId}")
    public ResponseEntity<NotificationPreferenceDto> upsertPreferences(
            @PathVariable Long userId,
            @Valid @RequestBody NotificationPreferenceDto dto) {
        return ResponseEntity.ok(preferenceService.upsert(userId, dto));
    }

    @Operation(summary = "Unsubscribe a user from informative and marketing notifications")
    @PostMapping("/preferences/{userId}/unsubscribe")
    public ResponseEntity<NotificationPreferenceDto> unsubscribe(@PathVariable Long userId) {
        return ResponseEntity.ok(preferenceService.unsubscribe(userId));
    }
}

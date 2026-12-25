package com.ticketflow.notificationservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "notification_preferences")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long userId;

    private String email;

    @Column(length = 100)
    private String telegramChatId;

    @Builder.Default
    @Column(nullable = false)
    private boolean emailEnabled = true;

    @Builder.Default
    @Column(nullable = false)
    private boolean telegramEnabled = false;

    @Builder.Default
    @Column(nullable = false)
    private boolean transactionalEnabled = true;

    @Builder.Default
    @Column(nullable = false)
    private boolean informativeEnabled = true;

    @Builder.Default
    @Column(nullable = false)
    private boolean marketingEnabled = false;

    @Builder.Default
    @Column(nullable = false)
    private boolean unsubscribed = false;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}

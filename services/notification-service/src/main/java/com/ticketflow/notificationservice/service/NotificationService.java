package com.ticketflow.notificationservice.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class NotificationService {

    /**
     * Envoie une notification simulée (console).
     * À remplacer par un adaptateur SMTP/SMS en production.
     */
    public void send(String recipient, String subject, String body) {
        log.info("=== NOTIFICATION ===");
        log.info("To      : {}", recipient);
        log.info("Subject : {}", subject);
        log.info("Body    : {}", body);
        log.info("====================");
    }
}

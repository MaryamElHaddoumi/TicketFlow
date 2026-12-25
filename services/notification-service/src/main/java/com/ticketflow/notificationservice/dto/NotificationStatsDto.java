package com.ticketflow.notificationservice.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationStatsDto {
    private long total;
    private long sent;
    private long failed;
    private long skippedPreference;
    private long deadLetter;
    private long pending;
}

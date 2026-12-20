package com.ticketflow.notificationservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationPreferenceDto {

    private Long userId;

    @Email(message = "Invalid email format")
    @Size(max = 255)
    private String email;

    @Size(max = 100)
    private String telegramChatId;

    private Boolean emailEnabled;
    private Boolean telegramEnabled;
    private Boolean transactionalEnabled;
    private Boolean informativeEnabled;
    private Boolean marketingEnabled;
    private Boolean unsubscribed;
}

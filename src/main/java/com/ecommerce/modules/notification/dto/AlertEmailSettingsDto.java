package com.ecommerce.modules.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlertEmailSettingsDto {
    private Long id;
    private boolean enabled;
    private String recipientEmails;
    private String smtpHost;
    private int smtpPort;
    private String smtpUsername;
    private boolean hasSmtpPassword;
    private String fromEmail;
    private String fromName;
    private boolean useTls;
    private String updatedBy;
    private Instant updatedAt;
}

package com.ecommerce.modules.notification.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateAlertEmailSettingsRequest {

    private boolean enabled;

    private String recipientEmails;

    @NotBlank(message = "SMTP host is required")
    private String smtpHost;

    @Min(value = 1, message = "SMTP port must be valid")
    @Max(value = 65535, message = "SMTP port must be valid")
    private int smtpPort = 587;

    private String smtpUsername;

    // Optional on update: blank preserves existing saved password
    private String smtpPassword;

    private String fromEmail;

    private String fromName;

    @Builder.Default
    private boolean useTls = true;
}

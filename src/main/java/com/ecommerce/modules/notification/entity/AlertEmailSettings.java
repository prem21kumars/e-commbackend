package com.ecommerce.modules.notification.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "alert_email_settings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlertEmailSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    @Builder.Default
    private boolean enabled = false;

    @Column(name = "recipient_emails", length = 1000)
    private String recipientEmails;

    @Column(name = "smtp_host", nullable = false, length = 255)
    @Builder.Default
    private String smtpHost = "smtp.gmail.com";

    @Column(name = "smtp_port", nullable = false)
    @Builder.Default
    private int smtpPort = 587;

    @Column(name = "smtp_username", length = 255)
    private String smtpUsername;

    @Column(name = "smtp_password", length = 500)
    private String smtpPassword;

    @Column(name = "from_email", length = 255)
    private String fromEmail;

    @Column(name = "from_name", nullable = false, length = 255)
    @Builder.Default
    private String fromName = "OO Toys Inventory Alerts";

    @Column(name = "use_tls", nullable = false)
    @Builder.Default
    private boolean useTls = true;

    @Column(name = "updated_by", length = 255)
    private String updatedBy;

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();

    @PrePersist
    @PreUpdate
    public void touch() {
        this.updatedAt = Instant.now();
    }
}

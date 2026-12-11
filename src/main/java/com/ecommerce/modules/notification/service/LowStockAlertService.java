package com.ecommerce.modules.notification.service;

import com.ecommerce.common.exception.BadRequestException;
import com.ecommerce.modules.inventory.entity.Inventory;
import com.ecommerce.modules.inventory.repository.InventoryRepository;
import com.ecommerce.modules.notification.dto.AlertEmailSettingsDto;
import com.ecommerce.modules.notification.dto.UpdateAlertEmailSettingsRequest;
import com.ecommerce.modules.notification.entity.AlertEmailSettings;
import com.ecommerce.modules.notification.repository.AlertEmailSettingsRepository;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

@Slf4j
@Service
@RequiredArgsConstructor
public class LowStockAlertService {

    private final AlertEmailSettingsRepository settingsRepository;
    private final InventoryRepository inventoryRepository;

    @Transactional(readOnly = true)
    public AlertEmailSettingsDto getSettings() {
        AlertEmailSettings settings = settingsRepository.findFirstByOrderByIdAsc()
                .orElseGet(() -> AlertEmailSettings.builder()
                        .enabled(false)
                        .smtpHost("smtp.gmail.com")
                        .smtpPort(587)
                        .fromName("OO Toys Inventory Alerts")
                        .useTls(true)
                        .build());
        return mapToDto(settings);
    }

    @Transactional
    public AlertEmailSettingsDto updateSettings(UpdateAlertEmailSettingsRequest request, String updatedBy) {
        AlertEmailSettings settings = settingsRepository.findFirstByOrderByIdAsc()
                .orElseGet(AlertEmailSettings::new);

        settings.setEnabled(request.isEnabled());
        settings.setRecipientEmails(request.getRecipientEmails() != null ? request.getRecipientEmails().trim() : null);
        settings.setSmtpHost(request.getSmtpHost().trim());
        settings.setSmtpPort(request.getSmtpPort());
        settings.setSmtpUsername(request.getSmtpUsername() != null ? request.getSmtpUsername().trim() : null);
        if (request.getSmtpPassword() != null && !request.getSmtpPassword().isBlank()) {
            String rawPwd = request.getSmtpPassword().trim();
            // Google displays 16-character App Passwords with spaces (xxxx xxxx xxxx xxxx); strip spaces for Gmail SMTP
            if (settings.getSmtpHost().toLowerCase().contains("gmail.com")
                    || settings.getSmtpHost().toLowerCase().contains("googlemail.com")) {
                rawPwd = rawPwd.replaceAll("\\s+", "");
            }
            settings.setSmtpPassword(rawPwd);
        }
        String fromEmail = (request.getFromEmail() != null && !request.getFromEmail().isBlank())
                ? request.getFromEmail().trim()
                : settings.getSmtpUsername();
        settings.setFromEmail(fromEmail);
        settings.setFromName(request.getFromName() != null && !request.getFromName().isBlank()
                ? request.getFromName().trim()
                : "OO Toys Inventory Alerts");
        settings.setUseTls(request.isUseTls());
        settings.setUpdatedBy(updatedBy != null ? updatedBy : "ADMIN");

        AlertEmailSettings saved = settingsRepository.save(settings);
        log.info("Updated alert email settings by {}: enabled={}, recipients={}, smtp={}:{}",
                updatedBy, saved.isEnabled(), saved.getRecipientEmails(), saved.getSmtpHost(), saved.getSmtpPort());
        return mapToDto(saved);
    }

    @Transactional(readOnly = true)
    public void sendTestEmail(String overrideRecipient) {
        AlertEmailSettings settings = settingsRepository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new BadRequestException("Please save your email configuration first."));

        String recipientsRaw = (overrideRecipient != null && !overrideRecipient.isBlank())
                ? overrideRecipient
                : settings.getRecipientEmails();

        String[] recipients = parseRecipients(recipientsRaw);
        if (recipients.length == 0) {
            throw new BadRequestException("Please provide at least one recipient email address.");
        }

        String subject = "[OO Toys] Test Inventory Alert Email";
        String html = buildHtmlEmail(
                "Email Alert Configuration Verified",
                "<p>Your <strong>OO Toys</strong> low-stock email alert system is configured and working properly.</p>" +
                        "<p>Whenever any product reaches its configured <strong>Low Stock Alert Threshold</strong>, an alert email will automatically be delivered to: <code>" +
                        String.join(", ", recipients) + "</code>.</p>"
        );

        dispatchHtmlMail(settings, recipients, subject, html);
    }

    @Transactional(readOnly = true)
    public int sendLowStockDigestNow() {
        AlertEmailSettings settings = settingsRepository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new BadRequestException("Please configure email settings first."));

        String[] recipients = parseRecipients(settings.getRecipientEmails());
        if (recipients.length == 0) {
            throw new BadRequestException("No recipient email addresses configured.");
        }

        List<Inventory> lowStockItems = inventoryRepository.findLowStockInventories(PageRequest.of(0, 100)).getContent();
        if (lowStockItems.isEmpty()) {
            throw new BadRequestException("No products are currently at or below their low stock alert threshold.");
        }

        StringBuilder rows = new StringBuilder();
        for (Inventory inv : lowStockItems) {
            int avail = inv.getAvailableToSell();
            String badgeColor = avail == 0 ? "#dc2626" : "#d97706";
            String statusText = avail == 0 ? "OUT OF STOCK" : "LOW STOCK";
            rows.append("<tr>")
                    .append("<td style='padding:8px 12px;border-bottom:1px solid #e2e8f0;'>").append(escapeHtml(inv.getProduct().getName())).append("</td>")
                    .append("<td style='padding:8px 12px;border-bottom:1px solid #e2e8f0;color:#64748b;'>").append(escapeHtml(inv.getProduct().getSku())).append("</td>")
                    .append("<td style='padding:8px 12px;border-bottom:1px solid #e2e8f0;font-weight:bold;color:").append(badgeColor).append(";'>").append(avail).append(" units</td>")
                    .append("<td style='padding:8px 12px;border-bottom:1px solid #e2e8f0;'>&le; ").append(inv.getLowStockThreshold()).append(" units</td>")
                    .append("<td style='padding:8px 12px;border-bottom:1px solid #e2e8f0;font-weight:bold;color:").append(badgeColor).append(";'>").append(statusText).append("</td>")
                    .append("</tr>");
        }

        String body = "<p>Here is the current summary of <strong>" + lowStockItems.size() + "</strong> product(s) that have reached or fallen below their low stock threshold:</p>" +
                "<table style='width:100%;border-collapse:collapse;font-size:14px;margin-top:12px;'>" +
                "<thead><tr style='background:#f8fafc;text-align:left;'>" +
                "<th style='padding:8px 12px;border-bottom:2px solid #cbd5e1;'>Product</th>" +
                "<th style='padding:8px 12px;border-bottom:2px solid #cbd5e1;'>SKU</th>" +
                "<th style='padding:8px 12px;border-bottom:2px solid #cbd5e1;'>Current Stock</th>" +
                "<th style='padding:8px 12px;border-bottom:2px solid #cbd5e1;'>Low Stock Alert</th>" +
                "<th style='padding:8px 12px;border-bottom:2px solid #cbd5e1;'>Status</th>" +
                "</tr></thead><tbody>" + rows + "</tbody></table>";

        String subject = "[OO Toys] Low Stock Summary Alert (" + lowStockItems.size() + " item" + (lowStockItems.size() == 1 ? "" : "s") + ")";
        dispatchHtmlMail(settings, recipients, subject, buildHtmlEmail("Low Stock Inventory Summary", body));
        return lowStockItems.size();
    }

    @Async
    public void sendLowStockAlertAsync(Long productId, String productName, String sku,
                                       int availableStock, int reservedStock, int threshold) {
        try {
            AlertEmailSettings settings = settingsRepository.findFirstByOrderByIdAsc().orElse(null);
            if (settings == null || !settings.isEnabled()) {
                log.debug("Low stock alert skipped for product {} (id={}): email alerts disabled or unconfigured", productName, productId);
                return;
            }

            String[] recipients = parseRecipients(settings.getRecipientEmails());
            if (recipients.length == 0) {
                log.warn("Low stock alert enabled but no recipient emails configured (product id={})", productId);
                return;
            }

            String stateLabel = availableStock == 0 ? "OUT OF STOCK" : "LOW STOCK ALERT";
            String badgeColor = availableStock == 0 ? "#dc2626" : "#d97706";
            String subject = "[" + stateLabel + "] " + productName + " (" + availableStock + " left)";

            String body = "<p>A product in your <strong>OO Toys</strong> catalog has reached its low stock alert threshold.</p>" +
                    "<div style='background:#f8fafc;border:1px solid #e2e8f0;border-radius:10px;padding:16px;margin:16px 0;'>" +
                    "<p style='margin:6px 0;'><strong>Product:</strong> " + escapeHtml(productName) + "</p>" +
                    "<p style='margin:6px 0;'><strong>SKU:</strong> " + escapeHtml(sku) + "</p>" +
                    "<p style='margin:6px 0;'><strong>Current Available Stock:</strong> <span style='color:" + badgeColor + ";font-weight:bold;font-size:16px;'>" + availableStock + " units</span></p>" +
                    "<p style='margin:6px 0;'><strong>Reserved in Pending Orders:</strong> " + reservedStock + " units</p>" +
                    "<p style='margin:6px 0;'><strong>Configured Low Stock Threshold:</strong> &le; " + threshold + " units</p>" +
                    "</div>" +
                    "<p style='color:#475569;'>Please restock this item in the Admin Inventory console to avoid missed sales.</p>";

            dispatchHtmlMail(settings, recipients, subject, buildHtmlEmail(stateLabel + ": " + escapeHtml(productName), body));
            log.info("Sent low stock alert email for product '{}' (SKU={}, stock={}, threshold={}) to {}",
                    productName, sku, availableStock, threshold, Arrays.toString(recipients));
        } catch (Exception ex) {
            log.error("Failed to send low stock alert email for product '{}' (id={}): {}", productName, productId, ex.getMessage());
        }
    }

    private void dispatchHtmlMail(AlertEmailSettings settings, String[] recipients, String subject, String htmlBody) {
        if (settings.getSmtpHost() == null || settings.getSmtpHost().isBlank()) {
            throw new BadRequestException("SMTP host is not configured.");
        }
        if (settings.getSmtpUsername() == null || settings.getSmtpUsername().isBlank()
                || settings.getSmtpPassword() == null || settings.getSmtpPassword().isBlank()) {
            throw new BadRequestException("SMTP username and password/app password are required to send emails.");
        }

        try {
            JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
            mailSender.setHost(settings.getSmtpHost().trim());
            mailSender.setPort(settings.getSmtpPort());
            mailSender.setUsername(settings.getSmtpUsername().trim());
            mailSender.setPassword(settings.getSmtpPassword());
            mailSender.setDefaultEncoding(StandardCharsets.UTF_8.name());

            Properties props = mailSender.getJavaMailProperties();
            props.put("mail.transport.protocol", "smtp");
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.connectiontimeout", "8000");
            props.put("mail.smtp.timeout", "8000");
            props.put("mail.smtp.writetimeout", "8000");

            if (settings.getSmtpPort() == 465) {
                props.put("mail.smtp.ssl.enable", "true");
            } else if (settings.isUseTls()) {
                props.put("mail.smtp.starttls.enable", "true");
                props.put("mail.smtp.starttls.required", "true");
            }

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());

            String fromAddr = (settings.getFromEmail() != null && !settings.getFromEmail().isBlank())
                    ? settings.getFromEmail().trim()
                    : settings.getSmtpUsername().trim();
            String fromName = (settings.getFromName() != null && !settings.getFromName().isBlank())
                    ? settings.getFromName().trim()
                    : "OO Toys Inventory Alerts";

            helper.setFrom(new InternetAddress(fromAddr, fromName));
            helper.setTo(recipients);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);

            mailSender.send(message);
        } catch (BadRequestException bre) {
            throw bre;
        } catch (Exception ex) {
            String msg = ex.getMessage() != null ? ex.getMessage() : "Unknown SMTP error";
            boolean isAuthErr = msg.toLowerCase().contains("authentication failed")
                    || msg.contains("535");
            if (isAuthErr && settings.getSmtpHost().toLowerCase().contains("gmail")) {
                throw new BadRequestException(
                        "Gmail SMTP Authentication failed for " + settings.getSmtpUsername() +
                        ". Google does not allow your regular Gmail password — generate a 16-character App Password at https://myaccount.google.com/apppasswords, save it, and retry."
                );
            }
            throw new BadRequestException("Failed to send email via SMTP (" + settings.getSmtpHost() + ":" + settings.getSmtpPort() + "): " + msg);
        }
    }

    private String[] parseRecipients(String raw) {
        if (raw == null || raw.isBlank()) {
            return new String[0];
        }
        return Arrays.stream(raw.split("[,;\\s]+"))
                .map(String::trim)
                .filter(s -> !s.isBlank() && s.contains("@"))
                .toArray(String[]::new);
    }

    private String buildHtmlEmail(String heading, String innerHtml) {
        String timestamp = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a z")
                .withZone(ZoneId.of("Asia/Kolkata"))
                .format(Instant.now());

        return "<!DOCTYPE html><html><body style='font-family:Arial,sans-serif;background:#f1f5f9;padding:24px;color:#0f172a;'>" +
                "<div style='max-width:640px;margin:0 auto;background:#ffffff;border-radius:16px;overflow:hidden;border:1px solid #e2e8f0;'>" +
                "<div style='background:linear-gradient(135deg,#0284c7,#7c3aed);padding:20px 24px;color:#ffffff;'>" +
                "<h2 style='margin:0;font-size:20px;'>OO Toys &mdash; Inventory Alert</h2>" +
                "<p style='margin:4px 0 0;font-size:12px;opacity:0.9;'>" + timestamp + "</p>" +
                "</div>" +
                "<div style='padding:24px;'>" +
                "<h3 style='margin-top:0;color:#0f172a;'>" + heading + "</h3>" +
                innerHtml +
                "</div>" +
                "<div style='background:#f8fafc;padding:14px 24px;font-size:12px;color:#64748b;border-top:1px solid #e2e8f0;'>" +
                "Sent automatically by OO Toys Admin Inventory System." +
                "</div>" +
                "</div></body></html>";
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private AlertEmailSettingsDto mapToDto(AlertEmailSettings s) {
        return AlertEmailSettingsDto.builder()
                .id(s.getId())
                .enabled(s.isEnabled())
                .recipientEmails(s.getRecipientEmails())
                .smtpHost(s.getSmtpHost())
                .smtpPort(s.getSmtpPort())
                .smtpUsername(s.getSmtpUsername())
                .hasSmtpPassword(s.getSmtpPassword() != null && !s.getSmtpPassword().isBlank())
                .fromEmail(s.getFromEmail())
                .fromName(s.getFromName())
                .useTls(s.isUseTls())
                .updatedBy(s.getUpdatedBy())
                .updatedAt(s.getUpdatedAt())
                .build();
    }
}

package com.ecommerce.modules.notification.controller;

import com.ecommerce.common.response.ApiResponse;
import com.ecommerce.modules.notification.dto.AlertEmailSettingsDto;
import com.ecommerce.modules.notification.dto.TestAlertEmailRequest;
import com.ecommerce.modules.notification.dto.UpdateAlertEmailSettingsRequest;
import com.ecommerce.modules.notification.service.LowStockAlertService;
import com.ecommerce.security.principal.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/settings/email-alerts")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
@Tag(name = "Admin Email Alert Settings", description = "Configure SMTP settings and recipient emails for automatic low stock alerts")
public class AdminEmailSettingsController {

    private final LowStockAlertService lowStockAlertService;

    @GetMapping
    @Operation(summary = "Get Email Alert Settings", description = "Retrieve SMTP and recipient configuration for inventory low stock alerts")
    public ResponseEntity<ApiResponse<AlertEmailSettingsDto>> getEmailAlertSettings() {
        return ResponseEntity.ok(ApiResponse.success(lowStockAlertService.getSettings()));
    }

    @PutMapping
    @Operation(summary = "Update Email Alert Settings", description = "Save SMTP host, credentials, and recipient addresses for low stock alerts")
    public ResponseEntity<ApiResponse<AlertEmailSettingsDto>> updateEmailAlertSettings(
            @Valid @RequestBody UpdateAlertEmailSettingsRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        String adminEmail = principal != null ? principal.getEmail() : "ADMIN";
        AlertEmailSettingsDto updated = lowStockAlertService.updateSettings(request, adminEmail);
        return ResponseEntity.ok(ApiResponse.success("Email alert configuration saved", updated));
    }

    @PostMapping("/test")
    @Operation(summary = "Send Test Alert Email", description = "Sends an immediate test email to verify SMTP credentials")
    public ResponseEntity<ApiResponse<Void>> sendTestEmail(
            @RequestBody(required = false) TestAlertEmailRequest request
    ) {
        String recipient = request != null ? request.getRecipientEmail() : null;
        lowStockAlertService.sendTestEmail(recipient);
        return ResponseEntity.ok(ApiResponse.messageOnly("Test alert email sent successfully"));
    }

    @PostMapping("/send-low-stock-digest")
    @Operation(summary = "Send Low Stock Digest Now", description = "Immediately emails a report of all products at or below their low stock threshold")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> sendLowStockDigestNow() {
        int count = lowStockAlertService.sendLowStockDigestNow();
        return ResponseEntity.ok(ApiResponse.success(
                "Low stock alert email sent for " + count + " product(s)",
                Map.of("lowStockCount", count)
        ));
    }
}

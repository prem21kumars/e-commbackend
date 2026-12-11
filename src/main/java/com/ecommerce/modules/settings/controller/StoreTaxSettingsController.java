package com.ecommerce.modules.settings.controller;

import com.ecommerce.common.response.ApiResponse;
import com.ecommerce.modules.settings.dto.GstSettingsDto;
import com.ecommerce.modules.settings.dto.UpdateGstSettingsRequest;
import com.ecommerce.modules.settings.service.StoreTaxSettingsService;
import com.ecommerce.security.principal.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Tag(name = "Store GST & Tax Settings", description = "Configure global GST percentage applied across all products and cart checkout")
public class StoreTaxSettingsController {

    private final StoreTaxSettingsService taxSettingsService;

    @GetMapping({"/api/v1/settings/gst", "/api/settings/gst"})
    @Operation(summary = "Get Active GST Settings", description = "Public endpoint returning store-wide GST rate and status")
    public ResponseEntity<ApiResponse<GstSettingsDto>> getGstSettings() {
        return ResponseEntity.ok(ApiResponse.success(taxSettingsService.getGstSettings()));
    }

    @PutMapping({"/api/v1/admin/settings/gst", "/api/admin/settings/gst"})
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Update GST Settings (Admin)", description = "Configures store-wide GST percentage applied automatically across all products and cart")
    public ResponseEntity<ApiResponse<GstSettingsDto>> updateGstSettings(
            @Valid @RequestBody UpdateGstSettingsRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        String adminUser = principal != null ? principal.getEmail() : "ADMIN";
        GstSettingsDto updated = taxSettingsService.updateGstSettings(request, adminUser);
        return ResponseEntity.ok(ApiResponse.success("GST configuration updated", updated));
    }
}

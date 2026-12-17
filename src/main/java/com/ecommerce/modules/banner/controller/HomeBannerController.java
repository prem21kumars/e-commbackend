package com.ecommerce.modules.banner.controller;

import com.ecommerce.common.response.ApiResponse;
import com.ecommerce.modules.banner.dto.BannerUpsertRequest;
import com.ecommerce.modules.banner.dto.HomeBannerDto;
import com.ecommerce.modules.banner.dto.StoreHomeBannersResponse;
import com.ecommerce.modules.banner.dto.UpdateBannerStatusRequest;
import com.ecommerce.modules.banner.service.HomeBannerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Home Banners & Seasonal Offers", description = "Public storefront carousel slides and Admin promotion management endpoints")
public class HomeBannerController {

    private final HomeBannerService homeBannerService;

    @GetMapping("/home-banners")
    @Operation(summary = "Get Live Storefront Banners", description = "Returns active, in-schedule hero slider items and seasonal offers grouped by placement")
    public ResponseEntity<ApiResponse<StoreHomeBannersResponse>> getStorefrontBanners() {
        return ResponseEntity.ok(ApiResponse.success(homeBannerService.getStorefrontBanners()));
    }

    @GetMapping("/admin/home-banners")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "List All Banners (Admin)", description = "Returns all hero slides and seasonal offers including inactive or scheduled entries")
    public ResponseEntity<ApiResponse<List<HomeBannerDto>>> getAllAdminBanners() {
        return ResponseEntity.ok(ApiResponse.success(homeBannerService.getAllAdminBanners()));
    }

    @PostMapping("/admin/home-banners")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Create Banner or Offer (Admin)", description = "Creates a new hero slider item or seasonal promotional card")
    public ResponseEntity<ApiResponse<HomeBannerDto>> createBanner(@Valid @RequestBody BannerUpsertRequest request) {
        HomeBannerDto created = homeBannerService.createBanner(request);
        return new ResponseEntity<>(ApiResponse.success("Home banner created successfully", created), HttpStatus.CREATED);
    }

    @PutMapping("/admin/home-banners/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Update Banner or Offer (Admin)", description = "Updates slide text, image URL, coupon code, order, schedule window, or status")
    public ResponseEntity<ApiResponse<HomeBannerDto>> updateBanner(
            @PathVariable Long id,
            @Valid @RequestBody BannerUpsertRequest request) {
        HomeBannerDto updated = homeBannerService.updateBanner(id, request);
        return ResponseEntity.ok(ApiResponse.success("Home banner updated successfully", updated));
    }

    @RequestMapping(value = "/admin/home-banners/{id}/status", method = {RequestMethod.PATCH, RequestMethod.PUT})
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Toggle Banner Status (Admin)", description = "Activates or deactivates a hero slide or seasonal offer")
    public ResponseEntity<ApiResponse<HomeBannerDto>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateBannerStatusRequest request) {
        HomeBannerDto updated = homeBannerService.updateStatus(id, request.getActive());
        String msg = updated.isActive() ? "Banner activated successfully" : "Banner deactivated successfully";
        return ResponseEntity.ok(ApiResponse.success(msg, updated));
    }

    @DeleteMapping("/admin/home-banners/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Delete Banner (Admin)", description = "Deletes a hero slide or seasonal offer")
    public ResponseEntity<ApiResponse<Void>> deleteBanner(@PathVariable Long id) {
        homeBannerService.deleteBanner(id);
        return ResponseEntity.ok(ApiResponse.messageOnly("Home banner deleted successfully"));
    }
}

package com.ecommerce.modules.coupon.controller;

import com.ecommerce.common.response.ApiResponse;
import com.ecommerce.modules.coupon.dto.CouponDto;
import com.ecommerce.modules.coupon.dto.CouponValidationResultDto;
import com.ecommerce.modules.coupon.dto.CreateCouponRequest;
import com.ecommerce.modules.coupon.dto.ValidateCouponRequest;
import com.ecommerce.modules.coupon.service.CouponService;
import com.ecommerce.security.principal.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Coupons & Discounts", description = "Endpoints for coupon verification, discount application, and coupon management")
public class CouponController {

    private final CouponService couponService;

    @GetMapping("/coupons/active")
    @Operation(summary = "List Active Public Coupons", description = "Lists currently active non-expired promo codes for storefront checkout")
    public ResponseEntity<ApiResponse<List<CouponDto>>> getPublicActiveCoupons() {
        return ResponseEntity.ok(ApiResponse.success(couponService.getPublicActiveCoupons()));
    }

    @PostMapping("/coupons/validate")
    @Operation(summary = "Validate Coupon", description = "Validates promo code against order subtotal and customer usage limits")
    public ResponseEntity<ApiResponse<CouponValidationResultDto>> validateCoupon(
            @Valid @RequestBody ValidateCouponRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = principal != null ? principal.getId() : null;
        CouponValidationResultDto result = couponService.validateCoupon(userId, request.getCode(), request.getSubtotal());
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/admin/coupons")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "List All Coupons (Admin)", description = "Retrieves all active and expired coupons with usage statistics")
    public ResponseEntity<ApiResponse<List<CouponDto>>> getAllCoupons() {
        List<CouponDto> coupons = couponService.getAllCoupons();
        return ResponseEntity.ok(ApiResponse.success(coupons));
    }

    @GetMapping("/admin/coupons/generate-code")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Generate Unique Coupon Code (Admin)", description = "Generates a unique promotional coupon code")
    public ResponseEntity<ApiResponse<Map<String, String>>> generateCouponCode(
            @RequestParam(defaultValue = "OOTOY") String prefix
    ) {
        String code = couponService.generateUniqueCode(prefix);
        return ResponseEntity.ok(ApiResponse.success(Map.of("code", code)));
    }

    @PostMapping("/admin/coupons")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Create Coupon (Admin)", description = "Creates a new percentage or fixed discount coupon with validity dates")
    public ResponseEntity<ApiResponse<CouponDto>> createCoupon(@Valid @RequestBody CreateCouponRequest request) {
        CouponDto created = couponService.createCoupon(request);
        return new ResponseEntity<>(ApiResponse.success("Coupon created successfully", created), HttpStatus.CREATED);
    }

    @PutMapping("/admin/coupons/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Update Coupon (Admin)", description = "Updates coupon value, limits, and validity time period")
    public ResponseEntity<ApiResponse<CouponDto>> updateCoupon(
            @PathVariable Long id,
            @Valid @RequestBody CreateCouponRequest request
    ) {
        CouponDto updated = couponService.updateCoupon(id, request);
        return ResponseEntity.ok(ApiResponse.success("Coupon updated successfully", updated));
    }

    @PatchMapping("/admin/coupons/{id}/toggle")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Toggle Coupon Status (Admin)", description = "Activates or pauses an existing coupon")
    public ResponseEntity<ApiResponse<CouponDto>> toggleCoupon(@PathVariable Long id) {
        CouponDto updated = couponService.toggleCouponStatus(id);
        return ResponseEntity.ok(ApiResponse.success("Coupon status updated", updated));
    }

    @DeleteMapping("/admin/coupons/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Delete Coupon (Admin)", description = "Deletes an unused coupon or deactivates a used coupon")
    public ResponseEntity<ApiResponse<Void>> deleteCoupon(@PathVariable Long id) {
        couponService.deleteCoupon(id);
        return ResponseEntity.ok(ApiResponse.messageOnly("Coupon deleted successfully"));
    }
}


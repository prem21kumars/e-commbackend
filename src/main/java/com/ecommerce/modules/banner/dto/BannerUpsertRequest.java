package com.ecommerce.modules.banner.dto;

import com.ecommerce.modules.banner.entity.BannerPlacementType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BannerUpsertRequest {

    private BannerPlacementType placementType;

    @NotBlank(message = "Banner title is required")
    @Size(max = 160, message = "Title cannot exceed 160 characters")
    private String title;

    @Size(max = 450, message = "Subtitle cannot exceed 450 characters")
    private String subtitle;

    @Size(max = 80, message = "Badge text cannot exceed 80 characters")
    private String badgeText;

    @Size(max = 80, message = "Discount label cannot exceed 80 characters")
    private String discountLabel;

    @Size(max = 50, message = "Coupon code cannot exceed 50 characters")
    private String couponCode;

    @NotBlank(message = "Banner image URL is required")
    @Size(max = 500, message = "Image URL cannot exceed 500 characters")
    private String imageUrl;

    @Size(max = 80, message = "CTA label cannot exceed 80 characters")
    private String ctaLabel;

    @Size(max = 300, message = "Target URL cannot exceed 300 characters")
    private String targetUrl;

    @Size(max = 40, message = "Theme color cannot exceed 40 characters")
    private String themeColor;

    private Integer displayOrder;

    private Instant startsAt;

    private Instant endsAt;

    private Boolean active;
}

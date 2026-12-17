package com.ecommerce.modules.banner.dto;

import com.ecommerce.modules.banner.entity.BannerPlacementType;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HomeBannerDto {
    private Long id;
    private BannerPlacementType placementType;
    private String title;
    private String subtitle;
    private String badgeText;
    private String discountLabel;
    private String couponCode;
    private String imageUrl;
    private String ctaLabel;
    private String targetUrl;
    private String themeColor;
    private int displayOrder;
    private Instant startsAt;
    private Instant endsAt;
    private boolean active;
    private boolean liveNow;
    private Instant createdAt;
    private Instant updatedAt;
}

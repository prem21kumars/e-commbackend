package com.ecommerce.modules.banner.entity;

import com.ecommerce.common.audit.AuditableEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Dynamic homepage slide or seasonal promotional offer managed by Admin.
 */
@Entity
@Table(name = "home_banners")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HomeBanner extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "placement_type", nullable = false, length = 30)
    @Builder.Default
    private BannerPlacementType placementType = BannerPlacementType.HERO_SLIDE;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(length = 450)
    private String subtitle;

    @Column(name = "badge_text", length = 80)
    private String badgeText;

    @Column(name = "discount_label", length = 80)
    private String discountLabel;

    @Column(name = "coupon_code", length = 50)
    private String couponCode;

    @Column(name = "image_url", nullable = false, length = 500)
    private String imageUrl;

    @Column(name = "cta_label", length = 80)
    @Builder.Default
    private String ctaLabel = "Shop Now";

    @Column(name = "target_url", length = 300)
    @Builder.Default
    private String targetUrl = "/products";

    @Column(name = "theme_color", length = 40)
    @Builder.Default
    private String themeColor = "ocean-blue";

    @Column(name = "display_order", nullable = false)
    @Builder.Default
    private int displayOrder = 0;

    @Column(name = "starts_at")
    private Instant startsAt;

    @Column(name = "ends_at")
    private Instant endsAt;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;

    public boolean isCurrentlyLive(Instant now) {
        if (!active) {
            return false;
        }
        if (startsAt != null && now.isBefore(startsAt)) {
            return false;
        }
        return endsAt == null || !now.isAfter(endsAt);
    }
}

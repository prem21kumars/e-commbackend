package com.ecommerce.modules.banner.service;

import com.ecommerce.common.exception.BadRequestException;
import com.ecommerce.common.exception.ResourceNotFoundException;
import com.ecommerce.modules.banner.dto.BannerUpsertRequest;
import com.ecommerce.modules.banner.dto.HomeBannerDto;
import com.ecommerce.modules.banner.dto.StoreHomeBannersResponse;
import com.ecommerce.modules.banner.entity.BannerPlacementType;
import com.ecommerce.modules.banner.entity.HomeBanner;
import com.ecommerce.modules.banner.repository.HomeBannerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class HomeBannerService {

    private final HomeBannerRepository homeBannerRepository;

    @Transactional(readOnly = true)
    public StoreHomeBannersResponse getStorefrontBanners() {
        Instant now = Instant.now();
        List<HomeBanner> live = homeBannerRepository.findLiveBanners(now);

        List<HomeBannerDto> heroSlides = live.stream()
                .filter(b -> b.getPlacementType() == BannerPlacementType.HERO_SLIDE)
                .map(b -> mapToDto(b, now))
                .toList();

        List<HomeBannerDto> seasonalOffers = live.stream()
                .filter(b -> b.getPlacementType() == BannerPlacementType.SEASONAL_OFFER)
                .map(b -> mapToDto(b, now))
                .toList();

        return StoreHomeBannersResponse.builder()
                .heroSlides(heroSlides)
                .seasonalOffers(seasonalOffers)
                .build();
    }

    @Transactional(readOnly = true)
    public List<HomeBannerDto> getAllAdminBanners() {
        Instant now = Instant.now();
        return homeBannerRepository.findAllByOrderByPlacementTypeAscDisplayOrderAscIdAsc().stream()
                .map(b -> mapToDto(b, now))
                .toList();
    }

    @Transactional
    public HomeBannerDto createBanner(BannerUpsertRequest request) {
        validateScheduleWindow(request.getStartsAt(), request.getEndsAt());

        HomeBanner banner = HomeBanner.builder()
                .placementType(request.getPlacementType() != null ? request.getPlacementType() : BannerPlacementType.HERO_SLIDE)
                .title(request.getTitle().trim())
                .subtitle(trimToNull(request.getSubtitle()))
                .badgeText(trimToNull(request.getBadgeText()))
                .discountLabel(trimToNull(request.getDiscountLabel()))
                .couponCode(normalizeCouponCode(request.getCouponCode()))
                .imageUrl(request.getImageUrl().trim())
                .ctaLabel(defaultIfBlank(request.getCtaLabel(), "Shop Now"))
                .targetUrl(defaultIfBlank(request.getTargetUrl(), "/products"))
                .themeColor(defaultIfBlank(request.getThemeColor(), "ocean-blue"))
                .displayOrder(request.getDisplayOrder() != null ? Math.max(0, request.getDisplayOrder()) : 0)
                .startsAt(request.getStartsAt())
                .endsAt(request.getEndsAt())
                .active(request.getActive() == null || request.getActive())
                .build();

        HomeBanner saved = homeBannerRepository.save(banner);
        log.info("Created home banner id={}, type={}, title='{}'", saved.getId(), saved.getPlacementType(), saved.getTitle());
        return mapToDto(saved, Instant.now());
    }

    @Transactional
    public HomeBannerDto updateBanner(Long id, BannerUpsertRequest request) {
        HomeBanner banner = findBanner(id);
        validateScheduleWindow(request.getStartsAt(), request.getEndsAt());

        if (request.getPlacementType() != null) {
            banner.setPlacementType(request.getPlacementType());
        }
        banner.setTitle(request.getTitle().trim());
        banner.setSubtitle(trimToNull(request.getSubtitle()));
        banner.setBadgeText(trimToNull(request.getBadgeText()));
        banner.setDiscountLabel(trimToNull(request.getDiscountLabel()));
        banner.setCouponCode(normalizeCouponCode(request.getCouponCode()));
        banner.setImageUrl(request.getImageUrl().trim());
        banner.setCtaLabel(defaultIfBlank(request.getCtaLabel(), "Shop Now"));
        banner.setTargetUrl(defaultIfBlank(request.getTargetUrl(), "/products"));
        banner.setThemeColor(defaultIfBlank(request.getThemeColor(), "ocean-blue"));
        if (request.getDisplayOrder() != null) {
            banner.setDisplayOrder(Math.max(0, request.getDisplayOrder()));
        }
        banner.setStartsAt(request.getStartsAt());
        banner.setEndsAt(request.getEndsAt());
        if (request.getActive() != null) {
            banner.setActive(request.getActive());
        }

        HomeBanner saved = homeBannerRepository.save(banner);
        log.info("Updated home banner id={}, type={}, title='{}'", saved.getId(), saved.getPlacementType(), saved.getTitle());
        return mapToDto(saved, Instant.now());
    }

    @Transactional
    public HomeBannerDto updateStatus(Long id, boolean active) {
        HomeBanner banner = findBanner(id);
        banner.setActive(active);
        HomeBanner saved = homeBannerRepository.save(banner);
        log.info("Home banner id={} marked active={}", id, active);
        return mapToDto(saved, Instant.now());
    }

    @Transactional
    public void deleteBanner(Long id) {
        HomeBanner banner = findBanner(id);
        homeBannerRepository.delete(banner);
        log.info("Deleted home banner id={}", id);
    }

    private HomeBanner findBanner(Long id) {
        return homeBannerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Home banner", "id", id));
    }

    private void validateScheduleWindow(Instant startsAt, Instant endsAt) {
        if (startsAt != null && endsAt != null && endsAt.isBefore(startsAt)) {
            throw new BadRequestException("Offer end time must be after start time");
        }
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String normalizeCouponCode(String code) {
        String trimmed = trimToNull(code);
        return trimmed != null ? trimmed.toUpperCase() : null;
    }

    private String defaultIfBlank(String val, String fallback) {
        String trimmed = trimToNull(val);
        return trimmed != null ? trimmed : fallback;
    }

    private HomeBannerDto mapToDto(HomeBanner b, Instant now) {
        return HomeBannerDto.builder()
                .id(b.getId())
                .placementType(b.getPlacementType())
                .title(b.getTitle())
                .subtitle(b.getSubtitle())
                .badgeText(b.getBadgeText())
                .discountLabel(b.getDiscountLabel())
                .couponCode(b.getCouponCode())
                .imageUrl(b.getImageUrl())
                .ctaLabel(b.getCtaLabel())
                .targetUrl(b.getTargetUrl())
                .themeColor(b.getThemeColor())
                .displayOrder(b.getDisplayOrder())
                .startsAt(b.getStartsAt())
                .endsAt(b.getEndsAt())
                .active(b.isActive())
                .liveNow(b.isCurrentlyLive(now))
                .createdAt(b.getCreatedAt())
                .updatedAt(b.getUpdatedAt())
                .build();
    }
}

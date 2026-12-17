package com.ecommerce.banner;

import com.ecommerce.common.exception.BadRequestException;
import com.ecommerce.modules.banner.dto.BannerUpsertRequest;
import com.ecommerce.modules.banner.dto.HomeBannerDto;
import com.ecommerce.modules.banner.dto.StoreHomeBannersResponse;
import com.ecommerce.modules.banner.entity.BannerPlacementType;
import com.ecommerce.modules.banner.entity.HomeBanner;
import com.ecommerce.modules.banner.repository.HomeBannerRepository;
import com.ecommerce.modules.banner.service.HomeBannerService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("HomeBannerService Unit Tests")
class HomeBannerServiceTest {

    @Mock
    private HomeBannerRepository homeBannerRepository;

    @InjectMocks
    private HomeBannerService homeBannerService;

    @Test
    @DisplayName("getStorefrontBanners groups live hero slides and seasonal offers")
    void testGetStorefrontBannersGrouping() {
        HomeBanner slide = HomeBanner.builder()
                .id(1L)
                .placementType(BannerPlacementType.HERO_SLIDE)
                .title("Pongal Slide")
                .imageUrl("/api/v1/uploads/banners/pongal.jpg")
                .couponCode("PONGAL25")
                .displayOrder(1)
                .active(true)
                .build();

        HomeBanner offer = HomeBanner.builder()
                .id(2L)
                .placementType(BannerPlacementType.SEASONAL_OFFER)
                .title("New Year Offer")
                .imageUrl("/api/v1/uploads/banners/newyear.jpg")
                .discountLabel("20% OFF")
                .displayOrder(1)
                .active(true)
                .build();

        when(homeBannerRepository.findLiveBanners(any(Instant.class))).thenReturn(List.of(slide, offer));

        StoreHomeBannersResponse result = homeBannerService.getStorefrontBanners();

        assertEquals(1, result.getHeroSlides().size());
        assertEquals("Pongal Slide", result.getHeroSlides().get(0).getTitle());
        assertEquals(1, result.getSeasonalOffers().size());
        assertEquals("New Year Offer", result.getSeasonalOffers().get(0).getTitle());
    }

    @Test
    @DisplayName("createBanner normalizes coupon code and rejects invalid schedule windows")
    void testCreateBannerValidationAndNormalization() {
        Instant now = Instant.now();
        BannerUpsertRequest invalid = BannerUpsertRequest.builder()
                .title("Invalid Schedule")
                .imageUrl("https://example.com/a.jpg")
                .startsAt(now.plus(5, ChronoUnit.DAYS))
                .endsAt(now.plus(1, ChronoUnit.DAYS))
                .build();

        assertThrows(BadRequestException.class, () -> homeBannerService.createBanner(invalid));

        BannerUpsertRequest valid = BannerUpsertRequest.builder()
                .placementType(BannerPlacementType.SEASONAL_OFFER)
                .title("Pongal Special")
                .imageUrl("/api/v1/uploads/banners/p.jpg")
                .couponCode(" pongal20 ")
                .build();

        when(homeBannerRepository.save(any(HomeBanner.class))).thenAnswer(inv -> {
            HomeBanner b = inv.getArgument(0);
            b.setId(10L);
            return b;
        });

        HomeBannerDto dto = homeBannerService.createBanner(valid);
        assertEquals(10L, dto.getId());
        assertEquals("PONGAL20", dto.getCouponCode());
        assertTrue(dto.isActive());
    }

    @Test
    @DisplayName("updateStatus toggles active flag")
    void testUpdateStatus() {
        HomeBanner banner = HomeBanner.builder()
                .id(5L)
                .placementType(BannerPlacementType.HERO_SLIDE)
                .title("Slide")
                .imageUrl("https://example.com/s.jpg")
                .active(true)
                .build();

        when(homeBannerRepository.findById(5L)).thenReturn(Optional.of(banner));
        when(homeBannerRepository.save(any(HomeBanner.class))).thenAnswer(inv -> inv.getArgument(0));

        HomeBannerDto updated = homeBannerService.updateStatus(5L, false);
        assertFalse(updated.isActive());
        verify(homeBannerRepository).save(banner);
    }
}

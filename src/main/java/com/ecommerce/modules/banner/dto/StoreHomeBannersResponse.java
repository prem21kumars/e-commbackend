package com.ecommerce.modules.banner.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StoreHomeBannersResponse {
    private List<HomeBannerDto> heroSlides;
    private List<HomeBannerDto> seasonalOffers;
}

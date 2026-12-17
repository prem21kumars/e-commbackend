package com.ecommerce.modules.banner.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateBannerStatusRequest {
    @NotNull(message = "Active flag is required")
    private Boolean active;
}

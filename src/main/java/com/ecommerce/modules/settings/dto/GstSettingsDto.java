package com.ecommerce.modules.settings.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GstSettingsDto {
    private Long id;
    private boolean enabled;
    private BigDecimal gstPercentage;
    private String gstLabel;
    private boolean applyToAllProducts;
    private String updatedBy;
    private Instant updatedAt;
}

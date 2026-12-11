package com.ecommerce.modules.settings.service;

import com.ecommerce.modules.settings.dto.GstSettingsDto;
import com.ecommerce.modules.settings.dto.UpdateGstSettingsRequest;
import com.ecommerce.modules.settings.entity.StoreTaxSettings;
import com.ecommerce.modules.settings.repository.StoreTaxSettingsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Slf4j
@Service
@RequiredArgsConstructor
public class StoreTaxSettingsService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private final StoreTaxSettingsRepository repository;

    @Transactional(readOnly = true)
    public GstSettingsDto getGstSettings() {
        StoreTaxSettings settings = repository.findFirstByOrderByIdAsc()
                .orElseGet(() -> StoreTaxSettings.builder()
                        .enabled(true)
                        .gstPercentage(new BigDecimal("5.00"))
                        .gstLabel("GST")
                        .applyToAllProducts(true)
                        .build());
        return mapToDto(settings);
    }

    @Transactional
    public GstSettingsDto updateGstSettings(UpdateGstSettingsRequest request, String updatedBy) {
        StoreTaxSettings settings = repository.findFirstByOrderByIdAsc()
                .orElseGet(StoreTaxSettings::new);

        settings.setEnabled(request.isEnabled());
        settings.setGstPercentage(request.getGstPercentage().setScale(2, RoundingMode.HALF_UP));
        settings.setGstLabel(request.getGstLabel() != null && !request.getGstLabel().isBlank()
                ? request.getGstLabel().trim()
                : "GST");
        settings.setApplyToAllProducts(request.isApplyToAllProducts());
        settings.setUpdatedBy(updatedBy != null ? updatedBy : "ADMIN");

        StoreTaxSettings saved = repository.save(settings);
        log.info("Updated store GST settings by {}: enabled={}, gstPercentage={}%, applyToAllProducts={}",
                updatedBy, saved.isEnabled(), saved.getGstPercentage(), saved.isApplyToAllProducts());
        return mapToDto(saved);
    }

    @Transactional(readOnly = true)
    public BigDecimal getEffectiveGstPercentage() {
        GstSettingsDto settings = getGstSettings();
        if (!settings.isEnabled() || settings.getGstPercentage() == null
                || settings.getGstPercentage().compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return settings.getGstPercentage();
    }

    @Transactional(readOnly = true)
    public BigDecimal calculateGst(BigDecimal taxableAmount) {
        if (taxableAmount == null || taxableAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal rate = getEffectiveGstPercentage();
        if (rate.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return taxableAmount.multiply(rate)
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
    }

    private GstSettingsDto mapToDto(StoreTaxSettings s) {
        return GstSettingsDto.builder()
                .id(s.getId())
                .enabled(s.isEnabled())
                .gstPercentage(s.getGstPercentage())
                .gstLabel(s.getGstLabel())
                .applyToAllProducts(s.isApplyToAllProducts())
                .updatedBy(s.getUpdatedBy())
                .updatedAt(s.getUpdatedAt())
                .build();
    }
}

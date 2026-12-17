package com.ecommerce.modules.cart.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateCartSelectionRequest {
    @NotNull(message = "Selected flag is required")
    private Boolean selected;
}

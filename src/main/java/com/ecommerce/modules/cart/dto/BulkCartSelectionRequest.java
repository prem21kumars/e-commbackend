package com.ecommerce.modules.cart.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulkCartSelectionRequest {
    @NotNull(message = "Selected flag is required")
    private Boolean selected;

    private List<Long> itemIds;
}

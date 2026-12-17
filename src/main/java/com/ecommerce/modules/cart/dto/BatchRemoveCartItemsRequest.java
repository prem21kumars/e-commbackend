package com.ecommerce.modules.cart.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchRemoveCartItemsRequest {
    @NotEmpty(message = "At least one cart item ID is required")
    private List<Long> itemIds;
}

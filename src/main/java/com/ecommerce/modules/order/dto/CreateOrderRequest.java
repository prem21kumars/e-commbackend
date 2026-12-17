package com.ecommerce.modules.order.dto;

import jakarta.validation.Valid;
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
public class CreateOrderRequest {

    @NotNull(message = "Shipping address ID is required")
    private Long shippingAddressId;

    private Long billingAddressId;

    private String couponCode;

    private String paymentMethod;

    private List<Long> selectedProductIds;

    private List<Long> selectedCartItemIds;

    @Valid
    private List<DirectOrderItemRequest> directItems;
}


package com.ecommerce.modules.cart.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartDto {
    private Long id;
    private Long userId;
    private List<CartItemDto> items;
    private int totalQuantity;
    private int selectedQuantity;
    private boolean allSelected;
    private BigDecimal subtotal;
    private BigDecimal gstPercentage;
    private BigDecimal gstAmount;
    private String gstLabel;
    private boolean gstEnabled;
    private BigDecimal estimatedShipping;
    private BigDecimal totalAmount;
    private boolean allItemsInStock;
    private boolean hasInactiveItems;
    private boolean hasInactiveSelectedItems;
}


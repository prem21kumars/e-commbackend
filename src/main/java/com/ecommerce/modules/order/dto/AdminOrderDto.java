package com.ecommerce.modules.order.dto;

import com.ecommerce.modules.order.entity.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminOrderDto {
    private Long id;
    private String orderNumber;
    private OrderStatus status;
    private BigDecimal totalAmount;
    private BigDecimal subtotal;
    private BigDecimal taxAmount;
    private BigDecimal shippingFee;
    private BigDecimal discountAmount;
    private String currency;
    private Long userId;
    private String customerName;
    private String customerEmail;
    private String customerPhone;
    private int itemCount;
    private String shippingAddressSnapshot;
    private List<OrderItemDto> items;
    private String paymentMethod;
    private String paymentStatus;
    private Long shipmentId;
    private String carrier;
    private String trackingNumber;
    private String trackingUrl;
    private String shipmentStatus;
    private Instant createdAt;
}


package com.ecommerce.modules.shipping.dto;

import com.ecommerce.modules.order.entity.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateOrderTrackingRequest {
    private String carrier;
    private String trackingNumber;
    private String trackingUrl;
    private OrderStatus status;
    private String notes;
}

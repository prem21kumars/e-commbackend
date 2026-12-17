package com.ecommerce.modules.product.dto;

import com.ecommerce.modules.product.entity.ShareChannel;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductShareResponse {
    private Long productId;
    private String productName;
    private String productSlug;
    private BigDecimal effectivePrice;
    private String primaryImageUrl;
    private ShareChannel channel;
    private String shareCode;
    private String shareUrl;
    private String shareMessage;
    private long shareCount;
    private Instant sharedAt;
}

package com.ecommerce.modules.product.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Audit and analytics record for a customer sharing a product with friends.
 */
@Entity
@Table(name = "product_shares")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductShare {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "user_id")
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private ShareChannel channel = ShareChannel.COPY_LINK;

    @Column(name = "share_code", nullable = false, unique = true, length = 64)
    private String shareCode;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();
}

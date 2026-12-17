package com.ecommerce.modules.product.service;

import com.ecommerce.common.exception.ResourceNotFoundException;
import com.ecommerce.modules.product.dto.ProductShareResponse;
import com.ecommerce.modules.product.dto.ShareProductRequest;
import com.ecommerce.modules.product.entity.Product;
import com.ecommerce.modules.product.entity.ProductImage;
import com.ecommerce.modules.product.entity.ProductShare;
import com.ecommerce.modules.product.entity.ProductStatus;
import com.ecommerce.modules.product.entity.ShareChannel;
import com.ecommerce.modules.product.repository.ProductRepository;
import com.ecommerce.modules.product.repository.ProductShareRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductShareService {

    private final ProductRepository productRepository;
    private final ProductShareRepository productShareRepository;

    @Transactional
    public ProductShareResponse recordShare(Long productId, Long userId, ShareProductRequest request) {
        Product product = findShareableProduct(productId);
        ShareChannel channel = request != null && request.getChannel() != null
                ? request.getChannel()
                : ShareChannel.COPY_LINK;

        String shareCode = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        ProductShare share = ProductShare.builder()
                .productId(product.getId())
                .userId(userId)
                .channel(channel)
                .shareCode(shareCode)
                .build();
        productShareRepository.save(share);

        long totalShares = productShareRepository.countByProductId(product.getId());
        String origin = sanitizeOrigin(request != null ? request.getClientOrigin() : null);
        String shareUrl = buildShareUrl(origin, product.getId(), shareCode);

        log.info("Product shared: productId={}, channel={}, userId={}, totalShares={}",
                productId, channel, userId, totalShares);

        return ProductShareResponse.builder()
                .productId(product.getId())
                .productName(product.getName())
                .productSlug(product.getSlug())
                .effectivePrice(product.getEffectivePrice())
                .primaryImageUrl(resolvePrimaryImage(product))
                .channel(channel)
                .shareCode(shareCode)
                .shareUrl(shareUrl)
                .shareMessage(buildShareMessage(product, shareUrl))
                .shareCount(totalShares)
                .sharedAt(share.getCreatedAt())
                .build();
    }

    @Transactional(readOnly = true)
    public ProductShareResponse getShareSummary(Long productId, String clientOrigin) {
        Product product = findShareableProduct(productId);
        long totalShares = productShareRepository.countByProductId(product.getId());
        String origin = sanitizeOrigin(clientOrigin);
        String shareUrl = buildShareUrl(origin, product.getId(), null);

        return ProductShareResponse.builder()
                .productId(product.getId())
                .productName(product.getName())
                .productSlug(product.getSlug())
                .effectivePrice(product.getEffectivePrice())
                .primaryImageUrl(resolvePrimaryImage(product))
                .channel(ShareChannel.COPY_LINK)
                .shareUrl(shareUrl)
                .shareMessage(buildShareMessage(product, shareUrl))
                .shareCount(totalShares)
                .build();
    }

    private Product findShareableProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));
        if (product.getStatus() == ProductStatus.ARCHIVED) {
            throw new ResourceNotFoundException("Product", "id", productId);
        }
        return product;
    }

    private String sanitizeOrigin(String origin) {
        if (origin == null || origin.isBlank()) {
            return "";
        }
        String trimmed = origin.trim();
        if (!(trimmed.startsWith("http://") || trimmed.startsWith("https://"))) {
            return "";
        }
        return trimmed.replaceAll("/+$", "");
    }

    private String buildShareUrl(String origin, Long productId, String shareCode) {
        String basePath = origin + "/products/" + productId;
        return shareCode != null && !shareCode.isBlank()
                ? basePath + "?ref=" + shareCode
                : basePath;
    }

    private String buildShareMessage(Product product, String shareUrl) {
        return String.format(
                "Check out \"%s\" on OO Toys (₹%s)! %s",
                product.getName(),
                product.getEffectivePrice() != null ? product.getEffectivePrice().stripTrailingZeros().toPlainString() : "0",
                shareUrl
        );
    }

    private String resolvePrimaryImage(Product product) {
        if (product.getImages() == null || product.getImages().isEmpty()) {
            return null;
        }
        return product.getImages().stream()
                .filter(ProductImage::isPrimary)
                .map(ProductImage::getImageUrl)
                .findFirst()
                .orElse(product.getImages().get(0).getImageUrl());
    }
}

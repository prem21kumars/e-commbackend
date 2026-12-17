package com.ecommerce.product;

import com.ecommerce.common.exception.ResourceNotFoundException;
import com.ecommerce.modules.product.dto.ProductShareResponse;
import com.ecommerce.modules.product.dto.ShareProductRequest;
import com.ecommerce.modules.product.entity.Product;
import com.ecommerce.modules.product.entity.ProductShare;
import com.ecommerce.modules.product.entity.ProductStatus;
import com.ecommerce.modules.product.entity.ShareChannel;
import com.ecommerce.modules.product.repository.ProductRepository;
import com.ecommerce.modules.product.repository.ProductShareRepository;
import com.ecommerce.modules.product.service.ProductShareService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductShareService Unit Tests")
class ProductShareServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductShareRepository productShareRepository;

    @InjectMocks
    private ProductShareService productShareService;

    @Test
    @DisplayName("recordShare saves event, builds referral URL, and returns total share count")
    void testRecordShare() {
        Product product = Product.builder()
                .id(12L)
                .name("RoboMaster Coding Kit")
                .slug("robomaster-coding-kit")
                .basePrice(new BigDecimal("3499.00"))
                .salePrice(new BigDecimal("2799.00"))
                .status(ProductStatus.PUBLISHED)
                .build();

        when(productRepository.findById(12L)).thenReturn(Optional.of(product));
        when(productShareRepository.save(any(ProductShare.class))).thenAnswer(inv -> inv.getArgument(0));
        when(productShareRepository.countByProductId(12L)).thenReturn(5L);

        ShareProductRequest req = ShareProductRequest.builder()
                .channel(ShareChannel.WHATSAPP)
                .clientOrigin("http://localhost:5174")
                .build();

        ProductShareResponse res = productShareService.recordShare(12L, 2L, req);

        assertEquals(12L, res.getProductId());
        assertEquals(ShareChannel.WHATSAPP, res.getChannel());
        assertEquals(5L, res.getShareCount());
        assertTrue(res.getShareUrl().startsWith("http://localhost:5174/products/12?ref="));
        assertTrue(res.getShareMessage().contains("RoboMaster Coding Kit"));
        verify(productShareRepository).save(any(ProductShare.class));
    }

    @Test
    @DisplayName("recordShare rejects archived products")
    void testArchivedProductRejected() {
        Product archived = Product.builder()
                .id(99L)
                .name("Old Toy")
                .slug("old-toy")
                .basePrice(new BigDecimal("100.00"))
                .status(ProductStatus.ARCHIVED)
                .build();

        when(productRepository.findById(99L)).thenReturn(Optional.of(archived));

        assertThrows(ResourceNotFoundException.class,
                () -> productShareService.recordShare(99L, null, null));
    }
}

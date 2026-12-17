package com.ecommerce.cart;

import com.ecommerce.modules.auth.entity.User;
import com.ecommerce.modules.auth.repository.UserRepository;
import com.ecommerce.modules.cart.dto.AddCartItemRequest;
import com.ecommerce.modules.cart.dto.CartDto;
import com.ecommerce.modules.cart.entity.Cart;
import com.ecommerce.modules.cart.entity.CartItem;
import com.ecommerce.modules.cart.repository.CartItemRepository;
import com.ecommerce.modules.cart.repository.CartRepository;
import com.ecommerce.modules.inventory.entity.Inventory;
import com.ecommerce.modules.product.entity.Product;
import com.ecommerce.modules.product.entity.ProductStatus;
import com.ecommerce.modules.product.repository.ProductRepository;
import com.ecommerce.modules.cart.service.CartService;
import com.ecommerce.modules.settings.dto.GstSettingsDto;
import com.ecommerce.modules.settings.service.StoreTaxSettingsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CartService Unit Tests")
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;
    @Mock
    private CartItemRepository cartItemRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private StoreTaxSettingsService taxSettingsService;

    @InjectMocks
    private CartService cartService;

    private User user;
    private Cart cart;
    private Product product;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).email("user@example.com").build();
        cart = Cart.builder().id(10L).user(user).items(new ArrayList<>()).build();

        product = Product.builder()
                .id(100L)
                .name("Lego Set")
                .slug("lego-set")
                .sku("LEGO-100")
                .basePrice(new BigDecimal("1200.00"))
                .salePrice(new BigDecimal("999.00")) // Effective price = 999.00
                .status(ProductStatus.PUBLISHED)
                .inventory(Inventory.builder().quantityAvailable(50).quantityReserved(0).build())
                .images(new ArrayList<>())
                .build();
    }

    @Test
    @DisplayName("Add item to cart calculates authoritative price and free shipping over INR 999")
    void testAddItemCalculatesAuthoritativePriceAndShipping() {
        when(cartRepository.findByUserIdWithItems(1L)).thenReturn(Optional.of(cart));
        when(productRepository.findById(100L)).thenReturn(Optional.of(product));
        when(cartItemRepository.findByCartIdAndProductId(10L, 100L)).thenReturn(Optional.empty());
        when(cartItemRepository.save(any(CartItem.class))).thenAnswer(i -> i.getArgument(0));

        AddCartItemRequest req = AddCartItemRequest.builder()
                .productId(100L)
                .quantity(1)
                .build();

        CartDto res = cartService.addItem(1L, req);

        assertNotNull(res);
        assertEquals(1, res.getItems().size());
        assertEquals(new BigDecimal("999.00"), res.getSubtotal());
        // INR 999 qualifies for free shipping
        assertEquals(BigDecimal.ZERO, res.getEstimatedShipping());
        assertEquals(new BigDecimal("999.00"), res.getTotalAmount());
        assertTrue(res.isAllItemsInStock());

        verify(cartItemRepository).save(any(CartItem.class));
    }

    @Test
    @DisplayName("Add item applies configured GST percentage to cart total")
    void testAddItemAppliesConfiguredGst() {
        when(cartRepository.findByUserIdWithItems(1L)).thenReturn(Optional.of(cart));
        when(productRepository.findById(100L)).thenReturn(Optional.of(product));
        when(cartItemRepository.findByCartIdAndProductId(10L, 100L)).thenReturn(Optional.empty());
        when(cartItemRepository.save(any(CartItem.class))).thenAnswer(i -> i.getArgument(0));
        when(taxSettingsService.getGstSettings()).thenReturn(
                GstSettingsDto.builder()
                        .enabled(true)
                        .gstPercentage(new BigDecimal("18.00"))
                        .gstLabel("GST")
                        .applyToAllProducts(true)
                        .build()
        );
        when(taxSettingsService.calculateGst(new BigDecimal("999.00"))).thenReturn(new BigDecimal("179.82"));

        AddCartItemRequest req = AddCartItemRequest.builder().productId(100L).quantity(1).build();
        CartDto res = cartService.addItem(1L, req);

        assertEquals(new BigDecimal("18.00"), res.getGstPercentage());
        assertEquals(new BigDecimal("179.82"), res.getGstAmount());
        assertEquals(new BigDecimal("1178.82"), res.getTotalAmount());
    }

    @Test
    @DisplayName("Unselecting cart item excludes it from subtotal and selectedQuantity while keeping it in cart")
    void testToggleItemSelectionExcludesUnselectedFromTotals() {
        CartItem item1 = CartItem.builder().id(11L).cart(cart).product(product).quantity(1).unitPrice(new BigDecimal("999.00")).selected(true).build();
        cart.getItems().add(item1);
        when(cartItemRepository.findByIdAndCartUserId(11L, 1L)).thenReturn(Optional.of(item1));
        when(cartItemRepository.save(any(CartItem.class))).thenAnswer(i -> i.getArgument(0));

        CartDto res = cartService.updateItemSelection(1L, 11L, false);

        assertEquals(1, res.getItems().size());
        assertFalse(res.getItems().getFirst().isSelected());
        assertEquals(1, res.getTotalQuantity());
        assertEquals(0, res.getSelectedQuantity());
        assertFalse(res.isAllSelected());
        assertEquals(BigDecimal.ZERO, res.getSubtotal());
        assertEquals(BigDecimal.ZERO, res.getTotalAmount());
    }
}


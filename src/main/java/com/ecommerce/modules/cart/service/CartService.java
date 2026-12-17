package com.ecommerce.modules.cart.service;

import com.ecommerce.common.exception.BadRequestException;
import com.ecommerce.common.exception.ResourceNotFoundException;
import com.ecommerce.modules.auth.entity.User;
import com.ecommerce.modules.auth.repository.UserRepository;
import com.ecommerce.modules.cart.dto.AddCartItemRequest;
import com.ecommerce.modules.cart.dto.BatchRemoveCartItemsRequest;
import com.ecommerce.modules.cart.dto.BulkCartSelectionRequest;
import com.ecommerce.modules.cart.dto.CartDto;
import com.ecommerce.modules.cart.dto.CartItemDto;
import com.ecommerce.modules.cart.dto.UpdateCartItemRequest;
import com.ecommerce.modules.cart.entity.Cart;
import com.ecommerce.modules.cart.entity.CartItem;
import com.ecommerce.modules.cart.repository.CartItemRepository;
import com.ecommerce.modules.cart.repository.CartRepository;
import com.ecommerce.modules.product.entity.Product;
import com.ecommerce.modules.product.entity.ProductImage;
import com.ecommerce.modules.product.entity.ProductStatus;
import com.ecommerce.modules.product.repository.ProductRepository;
import com.ecommerce.modules.settings.dto.GstSettingsDto;
import com.ecommerce.modules.settings.service.StoreTaxSettingsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final StoreTaxSettingsService taxSettingsService;

    @Transactional
    public CartDto getCart(Long userId) {
        Cart cart = getOrCreateCart(userId);
        return mapToCartDto(cart);
    }

    @Transactional
    public CartDto addItem(Long userId, AddCartItemRequest request) {
        Cart cart = getOrCreateCart(userId);

        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", request.getProductId()));

        if (product.getStatus() != ProductStatus.PUBLISHED) {
            throw new BadRequestException("Product is currently unavailable for purchase");
        }
        if (product.getCategory() != null && !product.getCategory().isActive()) {
            throw new BadRequestException("Category '" + product.getCategory().getName() + "' is currently Out of Stock");
        }

        int available = (product.getInventory() != null) ? product.getInventory().getAvailableToSell() : 0;
        if (available < request.getQuantity()) {
            throw new BadRequestException("Requested quantity (" + request.getQuantity() +
                    ") exceeds available stock (" + available + ")");
        }

        Optional<CartItem> existingItem = cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId());

        if (existingItem.isPresent()) {
            CartItem item = existingItem.get();
            int newQty = item.getQuantity() + request.getQuantity();
            if (available < newQty) {
                throw new BadRequestException("Combined quantity (" + newQty + ") exceeds available stock (" + available + ")");
            }
            item.setQuantity(newQty);
            // Re-sync with current authoritative effective price and select for checkout
            item.setUnitPrice(product.getEffectivePrice());
            item.setSelected(true);
            cartItemRepository.save(item);
        } else {
            CartItem newItem = CartItem.builder()
                    .cart(cart)
                    .product(product)
                    .quantity(request.getQuantity())
                    .unitPrice(product.getEffectivePrice())
                    .selected(true)
                    .build();
            cartItemRepository.save(newItem);
            cart.getItems().add(newItem);
        }

        return mapToCartDto(cart);
    }

    @Transactional
    public CartDto updateItem(Long userId, Long cartItemId, UpdateCartItemRequest request) {
        CartItem item = cartItemRepository.findByIdAndCartUserId(cartItemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item", "id", cartItemId));

        Product product = item.getProduct();
        int available = (product.getInventory() != null) ? product.getInventory().getAvailableToSell() : 0;

        if (available < request.getQuantity()) {
            throw new BadRequestException("Requested quantity (" + request.getQuantity() +
                    ") exceeds available stock (" + available + ")");
        }

        item.setQuantity(request.getQuantity());
        item.setUnitPrice(product.getEffectivePrice()); // Re-validate authoritative price
        cartItemRepository.save(item);

        return mapToCartDto(item.getCart());
    }

    @Transactional
    public CartDto removeItem(Long userId, Long cartItemId) {
        CartItem item = cartItemRepository.findByIdAndCartUserId(cartItemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item", "id", cartItemId));

        Cart cart = item.getCart();
        cart.getItems().remove(item);
        cartItemRepository.delete(item);

        return mapToCartDto(cart);
    }

    @Transactional
    public CartDto updateItemSelection(Long userId, Long cartItemId, Boolean selected) {
        CartItem item = cartItemRepository.findByIdAndCartUserId(cartItemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item", "id", cartItemId));

        boolean nextSelected = Boolean.TRUE.equals(selected);
        if (nextSelected && !isCartItemActive(item)) {
            throw new BadRequestException("Inactive or unavailable product cannot be selected for checkout");
        }

        item.setSelected(nextSelected);
        cartItemRepository.save(item);
        return mapToCartDto(item.getCart());
    }

    @Transactional
    public CartDto updateBulkSelection(Long userId, BulkCartSelectionRequest request) {
        Cart cart = getOrCreateCart(userId);
        boolean nextSelected = Boolean.TRUE.equals(request.getSelected());
        Set<Long> targetIds = (request.getItemIds() != null && !request.getItemIds().isEmpty())
                ? new HashSet<>(request.getItemIds())
                : null;

        List<CartItem> changed = new ArrayList<>();
        for (CartItem item : cart.getItems()) {
            if (targetIds == null || targetIds.contains(item.getId())) {
                item.setSelected(nextSelected && isCartItemActive(item));
                changed.add(item);
            }
        }
        if (!changed.isEmpty()) {
            cartItemRepository.saveAll(changed);
        }
        return mapToCartDto(cart);
    }

    private boolean isCartItemActive(CartItem item) {
        Product p = item.getProduct();
        if (p == null || p.getStatus() != ProductStatus.PUBLISHED) return false;
        return p.getCategory() == null || p.getCategory().isActive();
    }

    @Transactional
    public CartDto removeBatch(Long userId, BatchRemoveCartItemsRequest request) {
        Cart cart = getOrCreateCart(userId);
        Set<Long> idsToRemove = new HashSet<>(request.getItemIds());

        List<CartItem> matching = cart.getItems().stream()
                .filter(i -> idsToRemove.contains(i.getId()))
                .collect(Collectors.toList());

        if (!matching.isEmpty()) {
            cart.getItems().removeAll(matching);
            cartItemRepository.deleteAllInBatch(matching);
        }
        return mapToCartDto(cart);
    }

    @Transactional
    public void clearCart(Long userId) {
        Cart cart = getOrCreateCart(userId);
        cartItemRepository.deleteByCartId(cart.getId());
        cart.getItems().clear();
    }

    private Cart getOrCreateCart(Long userId) {
        return cartRepository.findByUserIdWithItems(userId)
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
                    Cart newCart = Cart.builder()
                            .user(user)
                            .items(new ArrayList<>())
                            .build();
                    return cartRepository.save(newCart);
                });
    }

    private CartDto mapToCartDto(Cart cart) {
        List<CartItemDto> itemDtos = cart.getItems().stream()
                .map(item -> {
                    Product p = item.getProduct();
                    int available = (p.getInventory() != null) ? p.getInventory().getAvailableToSell() : 0;
                    String primaryImg = p.getImages().stream()
                            .filter(ProductImage::isPrimary)
                            .map(ProductImage::getImageUrl)
                            .findFirst()
                            .orElse(p.getImages().isEmpty() ? null : p.getImages().getFirst().getImageUrl());

                    BigDecimal currentUnitPrice = p.getEffectivePrice(); // Fresh authoritative price
                    BigDecimal totalPrice = currentUnitPrice.multiply(BigDecimal.valueOf(item.getQuantity()));

                    boolean productActive = p.getStatus() == ProductStatus.PUBLISHED;
                    boolean categoryActive = p.getCategory() == null || p.getCategory().isActive();
                    String unavailableReason = null;
                    if (!productActive) {
                        unavailableReason = "Product is currently Inactive (Out of Stock)";
                    } else if (!categoryActive) {
                        unavailableReason = "Category '" + p.getCategory().getName() + "' is currently Inactive";
                    }

                    return CartItemDto.builder()
                            .id(item.getId())
                            .productId(p.getId())
                            .productName(p.getName())
                            .productSlug(p.getSlug())
                            .productSku(p.getSku())
                            .imageUrl(primaryImg)
                            .quantity(item.getQuantity())
                            .unitPrice(currentUnitPrice)
                            .totalPrice(totalPrice)
                            .availableStock(available)
                            .inStock(available >= item.getQuantity() && productActive && categoryActive)
                            .productActive(productActive)
                            .categoryActive(categoryActive)
                            .unavailableReason(unavailableReason)
                            .selected(item.isSelected())
                            .build();
                })
                .collect(Collectors.toList());

        List<CartItemDto> selectedDtos = itemDtos.stream()
                .filter(CartItemDto::isSelected)
                .collect(Collectors.toList());

        boolean hasInactiveItems = itemDtos.stream()
                .anyMatch(dto -> !dto.isProductActive() || !dto.isCategoryActive());
        boolean hasInactiveSelectedItems = selectedDtos.stream()
                .anyMatch(dto -> !dto.isProductActive() || !dto.isCategoryActive());

        BigDecimal subtotal = selectedDtos.stream()
                .map(CartItemDto::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int totalQty = itemDtos.stream()
                .mapToInt(CartItemDto::getQuantity)
                .sum();

        int selectedQty = selectedDtos.stream()
                .mapToInt(CartItemDto::getQuantity)
                .sum();

        boolean allSelected = !itemDtos.isEmpty() && selectedDtos.size() == itemDtos.size();

        // Dynamic GST calculation from admin StoreTaxSettings
        GstSettingsDto gstSettings = taxSettingsService != null ? taxSettingsService.getGstSettings() : null;
        boolean gstEnabled = gstSettings != null && gstSettings.isEnabled();
        BigDecimal gstPct = (gstEnabled && gstSettings.getGstPercentage() != null)
                ? gstSettings.getGstPercentage()
                : BigDecimal.ZERO;
        BigDecimal gstAmount = (gstEnabled && taxSettingsService != null && subtotal.compareTo(BigDecimal.ZERO) > 0)
                ? taxSettingsService.calculateGst(subtotal)
                : BigDecimal.ZERO;
        if (gstAmount == null) {
            gstAmount = BigDecimal.ZERO;
        }
        String gstLabel = (gstSettings != null && gstSettings.getGstLabel() != null)
                ? gstSettings.getGstLabel()
                : "GST";

        // Standard shipping rule: Free shipping on orders over INR 999, else INR 99
        BigDecimal shippingFee = (subtotal.compareTo(new BigDecimal("999.00")) >= 0 || subtotal.compareTo(BigDecimal.ZERO) == 0)
                ? BigDecimal.ZERO
                : new BigDecimal("99.00");

        BigDecimal total = subtotal.add(gstAmount).add(shippingFee);
        boolean allInStock = (selectedDtos.isEmpty() ? itemDtos : selectedDtos).stream()
                .allMatch(CartItemDto::isInStock);

        return CartDto.builder()
                .id(cart.getId())
                .userId(cart.getUser().getId())
                .items(itemDtos)
                .totalQuantity(totalQty)
                .selectedQuantity(selectedQty)
                .allSelected(allSelected)
                .subtotal(subtotal)
                .gstPercentage(gstPct)
                .gstAmount(gstAmount)
                .gstLabel(gstLabel)
                .gstEnabled(gstEnabled)
                .estimatedShipping(shippingFee)
                .totalAmount(total)
                .allItemsInStock(allInStock)
                .hasInactiveItems(hasInactiveItems)
                .hasInactiveSelectedItems(hasInactiveSelectedItems)
                .build();
    }
}


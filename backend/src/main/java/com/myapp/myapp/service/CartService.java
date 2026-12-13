package com.myapp.myapp.service;

import java.util.Optional;

import com.myapp.myapp.dto.AddCartRequest;
import com.myapp.myapp.dto.CartResponse;
import com.myapp.myapp.dto.UpdateCartItemRequest;
import com.myapp.myapp.exception.BadRequestException;
import com.myapp.myapp.exception.ResourceNotFoundException;
import com.myapp.myapp.mapper.CartMapper;
import com.myapp.myapp.model.Cart;
import com.myapp.myapp.model.CartItem;
import com.myapp.myapp.model.Product;
import com.myapp.myapp.model.ProductType;
import com.myapp.myapp.model.User;
import com.myapp.myapp.repository.CartItemRepository;
import com.myapp.myapp.repository.CartRepository;
import com.myapp.myapp.repository.ProductRepository;
import com.myapp.myapp.repository.UserRepository;
import com.myapp.myapp.security.AuthenticatedUser;
import com.myapp.myapp.security.OwnershipGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final CartMapper cartMapper;
    private final OwnershipGuard ownershipGuard;

    @Transactional(readOnly = true)
    public CartResponse getCart(Long userId) {
        findUserOrThrow(userId);
        return cartRepository.findByUserId(userId)
                .map(cartMapper::toResponse)
                .orElseGet(cartMapper::emptyResponse);
    }

    @Transactional
    public CartResponse addToCart(Long userId, AddCartRequest request) {
        User user = findUserOrThrow(userId);
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không tồn tại"));

        if (!product.isActive()) {
            throw new BadRequestException("Sản phẩm hiện không còn kinh doanh");
        }
        if (product.getProductType() == ProductType.AFFILIATE) {
            throw new BadRequestException("Sản phẩm Affiliate chỉ hỗ trợ mua qua liên kết sàn");
        }

        Cart cart = getOrCreateCart(user);
        Optional<CartItem> existingItemOpt = findCartItemByProductId(cart, product.getId());
        if (existingItemOpt.isPresent()) {
            CartItem existingItem = existingItemOpt.get();
            int newQty = existingItem.getQuantity() + request.getQuantity();
            validateStock(product, newQty, "Tồn kho không đủ cho số lượng mới");
            existingItem.setQuantity(newQty);
            cartItemRepository.save(existingItem);
        } else {
            validateStock(product, request.getQuantity(), "Tồn kho không đủ");
            CartItem newItem = new CartItem();
            newItem.setCart(cart);
            newItem.setProduct(product);
            newItem.setQuantity(request.getQuantity());
            CartItem savedItem = cartItemRepository.save(newItem);
            cart.getItems().add(savedItem);
        }

        return cartMapper.toResponse(cart);
    }

    @Transactional
    public CartResponse updateCartItem(
            AuthenticatedUser actor,
            Long itemId,
            UpdateCartItemRequest request) {
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không có trong giỏ hàng"));

        Cart cart = item.getCart();
        ownershipGuard.requireOwnerOrAdmin(
                actor,
                cart.getUser().getId(),
                "Bạn không có quyền chỉnh sửa giỏ hàng này");

        Product product = item.getProduct();
        if (!product.isActive() || product.getProductType() != ProductType.DIRECT) {
            throw new BadRequestException("Sản phẩm không khả dụng để đặt trực tiếp");
        }
        validateStock(product, request.quantity(), "Tồn kho không đủ");

        item.setQuantity(request.quantity());
        cartItemRepository.save(item);
        return cartMapper.toResponse(cart);
    }

    @Transactional
    public CartResponse removeCartItem(AuthenticatedUser actor, Long itemId) {
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không có trong giỏ hàng"));

        Cart cart = item.getCart();
        ownershipGuard.requireOwnerOrAdmin(
                actor,
                cart.getUser().getId(),
                "Bạn không có quyền chỉnh sửa giỏ hàng này");

        cart.getItems().remove(item);
        cartItemRepository.delete(item);
        return cartMapper.toResponse(cart);
    }

    @Transactional
    public CartResponse clearCart(Long userId) {
        findUserOrThrow(userId);
        cartRepository.findByUserId(userId).ifPresent(cart -> {
            cart.getItems().clear();
            cartRepository.save(cart);
        });
        return cartMapper.emptyResponse();
    }

    private User findUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User không tồn tại"));
    }

    private Cart getOrCreateCart(User user) {
        return cartRepository.findByUserId(user.getId()).orElseGet(() -> {
            Cart newCart = new Cart();
            newCart.setUser(user);
            return cartRepository.save(newCart);
        });
    }

    private Optional<CartItem> findCartItemByProductId(Cart cart, Long productId) {
        return cart.getItems().stream()
                .filter(item -> item.getProduct().getId().equals(productId))
                .findFirst();
    }

    private void validateStock(Product product, int requestedQuantity, String message) {
        if (product.getStockQuantity() < requestedQuantity) {
            throw new BadRequestException(message);
        }
    }
}

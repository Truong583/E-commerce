package com.myapp.myapp.service;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.myapp.myapp.dto.AddCartRequest;
import com.myapp.myapp.dto.CartResponse;
import com.myapp.myapp.exception.BadRequestException;
import com.myapp.myapp.exception.ResourceNotFoundException;
import com.myapp.myapp.mapper.CartMapper;
import com.myapp.myapp.model.Cart;
import com.myapp.myapp.model.CartItem;
import com.myapp.myapp.model.Product;
import com.myapp.myapp.model.User;
import com.myapp.myapp.repository.CartItemRepository;
import com.myapp.myapp.repository.CartRepository;
import com.myapp.myapp.repository.ProductRepository;
import com.myapp.myapp.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final CartMapper cartMapper;

    @Transactional
    public CartResponse removeFromCart(Long userId, Long productId) {
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Giỏ hàng không tồn tại"));

        CartItem itemToRemove = findCartItem(cart, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không có trong giỏ hàng"));

        cart.getItems().remove(itemToRemove);
        cartItemRepository.delete(itemToRemove);

        return cartMapper.toResponse(cart);
    }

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
        Cart cart = getOrCreateCart(user);
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không tồn tại"));

        Optional<CartItem> existingItemOpt = findCartItem(cart, product.getId());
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
            cartItemRepository.save(newItem);
            cart.getItems().add(newItem);
        }

        return cartMapper.toResponse(cart);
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

    private Optional<CartItem> findCartItem(Cart cart, Long productId) {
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

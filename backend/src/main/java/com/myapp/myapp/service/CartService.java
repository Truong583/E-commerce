package com.myapp.myapp.service;

import com.myapp.myapp.dto.AddCartRequest;
import com.myapp.myapp.dto.CartItemResponse;
import com.myapp.myapp.dto.CartResponse;
import com.myapp.myapp.model.Cart;
import com.myapp.myapp.model.CartItem;
import com.myapp.myapp.model.Product;
import com.myapp.myapp.model.User;
import com.myapp.myapp.repository.CartItemRepository;
import com.myapp.myapp.repository.CartRepository;
import com.myapp.myapp.repository.ProductRepository;
import com.myapp.myapp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Transactional
    public CartResponse removeFromCart(Long userId, Long productId) {
        Cart cart = cartRepository.findByUserId(userId);
        if (cart == null) {
            throw new IllegalArgumentException("Giỏ hàng không tồn tại");
        }

        // Tìm item chứa productId trong giỏ hàng
        CartItem itemToRemove = cart.getItems().stream()
                .filter(item -> item.getProduct().getId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không có trong giỏ hàng"));

        // Xóa item khỏi danh sách items của cart và xóa khỏi DB
        cart.getItems().remove(itemToRemove);
        cartItemRepository.delete(itemToRemove);

        return buildCartResponse(cart);
    }

    public CartResponse getCart(Long userId) {
        userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User không tồn tại"));

        Cart cart = cartRepository.findByUserId(userId);
        if (cart == null) {
            
            CartResponse emptyCart = new CartResponse();
            emptyCart.setCartId(null);
            emptyCart.setItems(List.of());
            emptyCart.setTotalPrice(BigDecimal.ZERO);
            return emptyCart;
        }

        return buildCartResponse(cart);
    }

    @Transactional
    public CartResponse addToCart(Long userId, AddCartRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User không tồn tại"));

        Cart cart = cartRepository.findByUserId(userId);
        if (cart == null) {
            cart = new Cart();
            cart.setUser(user);
            cart = cartRepository.save(cart);
        }

        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không tồn tại"));

        if (product.getStockQuantity() < request.getQuantity()) {
            throw new IllegalArgumentException("Tồn kho không đủ");
        }

        Cart finalCart = cart;
        CartItem existingItem = cart.getItems().stream()
                .filter(item -> item.getProduct().getId().equals(product.getId()))
                .findFirst()
                .orElse(null);

        if (existingItem != null) {
            int newQty = existingItem.getQuantity() + request.getQuantity();
            if (product.getStockQuantity() < newQty) {
                throw new IllegalArgumentException("Tồn kho không đủ cho số lượng mới");
            }
            existingItem.setQuantity(newQty);
            cartItemRepository.save(existingItem);
        } else {
            CartItem newItem = new CartItem();
            newItem.setCart(finalCart);
            newItem.setProduct(product);
            newItem.setQuantity(request.getQuantity());
            cartItemRepository.save(newItem);
            finalCart.getItems().add(newItem);
        }

        return buildCartResponse(finalCart);
    }

    private CartResponse buildCartResponse(Cart cart) {
        List<CartItemResponse> itemResponses = cart.getItems().stream()
                .map(item -> {
                    CartItemResponse ir = new CartItemResponse();
                    ir.setId(item.getId());
                    ir.setProductId(item.getProduct().getId());
                    ir.setProductName(item.getProduct().getName());
                    ir.setQuantity(item.getQuantity());
                    ir.setPrice(item.getProduct().getPrice());
                    ir.setSubtotal(item.getProduct().getPrice()
                            .multiply(BigDecimal.valueOf(item.getQuantity())));
                    return ir;
                })
                .collect(Collectors.toList());

        BigDecimal total = itemResponses.stream()
                .map(CartItemResponse::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        CartResponse response = new CartResponse();
        response.setCartId(cart.getId());
        response.setItems(itemResponses);
        response.setTotalPrice(total);
        return response;
    }
}


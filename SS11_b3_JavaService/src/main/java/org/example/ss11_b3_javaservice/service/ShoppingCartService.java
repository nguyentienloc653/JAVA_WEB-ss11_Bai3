package org.example.ss11_b3_javaservice.service;

import java.util.Optional;

import org.example.ss11_b3_javaservice.model.CartItem;
import org.example.ss11_b3_javaservice.model.Product;
import org.example.ss11_b3_javaservice.model.ShoppingCart;
import org.example.ss11_b3_javaservice.repository.CartRepository;
import org.example.ss11_b3_javaservice.repository.ProductRepository;

public class ShoppingCartService {

    private final ProductRepository productRepository;
    private final CartRepository cartRepository;

    public ShoppingCartService(ProductRepository productRepository, CartRepository cartRepository) {
        this.productRepository = productRepository;
        this.cartRepository = cartRepository;
    }

    public ShoppingCart addProductToCart(Long userId, Long productId, int quantity) {
        validatePositiveQuantity(quantity);

        Product product = requireProduct(productId);
        ShoppingCart cart = findCartByUserId(userId).orElseGet(() -> new ShoppingCart(userId));
        Optional<CartItem> existingItem = cart.findItemByProductId(productId);
        int requestedQuantity = existingItem.map(CartItem::getQuantity).orElse(0) + quantity;

        validateStock(product, requestedQuantity);

        if (existingItem.isPresent()) {
            refreshItem(existingItem.get(), product, requestedQuantity);
        } else {
            cart.getItems().add(CartItem.fromProduct(product, quantity));
        }

        return cartRepository.save(cart);
    }

    public ShoppingCart updateProductQuantity(Long userId, Long productId, int quantity) {
        validatePositiveQuantity(quantity);

        ShoppingCart cart = requireCart(userId);
        CartItem item = requireCartItem(cart, productId);
        Product product = requireProduct(productId);

        validateStock(product, quantity);
        refreshItem(item, product, quantity);

        return cartRepository.save(cart);
    }

    public ShoppingCart removeProductFromCart(Long userId, Long productId) {
        ShoppingCart cart = requireCart(userId);
        findProductById(productId);
        CartItem item = requireCartItem(cart, productId);

        cart.getItems().remove(item);
        return cartRepository.save(cart);
    }

    private void validatePositiveQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0");
        }
    }

    private void validateStock(Product product, int requestedQuantity) {
        if (product.getStockQuantity() < requestedQuantity) {
            throw new IllegalStateException("Insufficient stock for product " + product.getId());
        }
    }

    private ShoppingCart requireCart(Long userId) {
        return findCartByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found for user " + userId));
    }

    private Product requireProduct(Long productId) {
        return findProductById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));
    }

    private CartItem requireCartItem(ShoppingCart cart, Long productId) {
        return cart.findItemByProductId(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product is not in cart: " + productId));
    }

    private Optional<ShoppingCart> findCartByUserId(Long userId) {
        Optional<ShoppingCart> cart = cartRepository.findByUserId(userId);
        return cart == null ? Optional.empty() : cart;
    }

    private Optional<Product> findProductById(Long productId) {
        Optional<Product> product = productRepository.findById(productId);
        return product == null ? Optional.empty() : product;
    }

    private void refreshItem(CartItem item, Product product, int quantity) {
        item.setProductName(product.getName());
        item.setUnitPrice(product.getPrice());
        item.setQuantity(quantity);
    }
}

package org.example.ss11_b3_javaservice.repository;

import java.util.Optional;

import org.example.ss11_b3_javaservice.model.ShoppingCart;

public interface CartRepository {

    Optional<ShoppingCart> findByUserId(Long userId);

    ShoppingCart save(ShoppingCart cart);
}

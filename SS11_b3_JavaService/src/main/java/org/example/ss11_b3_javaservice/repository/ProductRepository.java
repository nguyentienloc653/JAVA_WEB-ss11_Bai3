package org.example.ss11_b3_javaservice.repository;

import java.util.Optional;

import org.example.ss11_b3_javaservice.model.Product;

public interface ProductRepository {

    Optional<Product> findById(Long productId);
}

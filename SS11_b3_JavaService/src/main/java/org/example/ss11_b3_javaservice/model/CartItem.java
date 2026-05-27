package org.example.ss11_b3_javaservice.model;

import java.math.BigDecimal;
import java.util.Objects;

public class CartItem {

    private Long productId;
    private String productName;
    private BigDecimal unitPrice;
    private int quantity;

    public CartItem(Long productId, String productName, BigDecimal unitPrice, int quantity) {
        this.productId = productId;
        this.productName = productName;
        this.unitPrice = Objects.requireNonNull(unitPrice, "unitPrice must not be null");
        this.quantity = quantity;
    }

    public static CartItem fromProduct(Product product, int quantity) {
        return new CartItem(product.getId(), product.getName(), product.getPrice(), quantity);
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = Objects.requireNonNull(unitPrice, "unitPrice must not be null");
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getLineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}

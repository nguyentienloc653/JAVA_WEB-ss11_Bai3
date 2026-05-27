package org.example.ss11_b3_javaservice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.example.ss11_b3_javaservice.model.CartItem;
import org.example.ss11_b3_javaservice.model.Product;
import org.example.ss11_b3_javaservice.model.ShoppingCart;
import org.example.ss11_b3_javaservice.repository.CartRepository;
import org.example.ss11_b3_javaservice.repository.ProductRepository;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ShoppingCartServiceTest {

    private static final Long USER_ID = 10L;
    private static final Long PRODUCT_ID = 99L;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CartRepository cartRepository;

    @InjectMocks
    private ShoppingCartService shoppingCartService;

    @Test
    void addProductToCart_addsNewProductToExistingCart() {
        Product product = product(PRODUCT_ID, "Keyboard", "120.00", 10);
        ShoppingCart cart = new ShoppingCart(USER_ID);

        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ShoppingCart result = shoppingCartService.addProductToCart(USER_ID, PRODUCT_ID, 2);

        ArgumentCaptor<ShoppingCart> cartCaptor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(productRepository).findById(PRODUCT_ID);
        verify(cartRepository).findByUserId(USER_ID);
        verify(cartRepository).save(cartCaptor.capture());

        ShoppingCart savedCart = cartCaptor.getValue();
        assertThat(result).isSameAs(savedCart);
        assertThat(savedCart.getItems()).hasSize(1);
        assertThat(savedCart.getItems().getFirst().getProductId()).isEqualTo(PRODUCT_ID);
        assertThat(savedCart.getItems().getFirst().getQuantity()).isEqualTo(2);
        assertThat(savedCart.getItems().getFirst().getUnitPrice()).isEqualByComparingTo("120.00");
        assertThat(savedCart.getTotalAmount()).isEqualByComparingTo("240.00");
    }

    @Test
    void addProductToCart_createsCartWhenCartDoesNotExist() {
        Product product = product(PRODUCT_ID, "Mouse", "25.50", 6);

        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        shoppingCartService.addProductToCart(USER_ID, PRODUCT_ID, 3);

        ArgumentCaptor<ShoppingCart> cartCaptor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(productRepository).findById(PRODUCT_ID);
        verify(cartRepository).findByUserId(USER_ID);
        verify(cartRepository).save(cartCaptor.capture());

        ShoppingCart savedCart = cartCaptor.getValue();
        assertThat(savedCart.getUserId()).isEqualTo(USER_ID);
        assertThat(savedCart.getItems()).singleElement()
                .satisfies(item -> {
                    assertThat(item.getProductId()).isEqualTo(PRODUCT_ID);
                    assertThat(item.getQuantity()).isEqualTo(3);
                    assertThat(item.getUnitPrice()).isEqualByComparingTo("25.50");
                });
        assertThat(savedCart.getTotalAmount()).isEqualByComparingTo("76.50");
    }

    @Test
    void addProductToCart_increasesExistingItemAndUsesCurrentPrice() {
        Product product = product(PRODUCT_ID, "Monitor", "199.99", 8);
        ShoppingCart cart = cartWithItem(USER_ID, PRODUCT_ID, "Old Monitor", "180.00", 2);

        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        shoppingCartService.addProductToCart(USER_ID, PRODUCT_ID, 3);

        ArgumentCaptor<ShoppingCart> cartCaptor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(productRepository).findById(PRODUCT_ID);
        verify(cartRepository).findByUserId(USER_ID);
        verify(cartRepository).save(cartCaptor.capture());

        CartItem savedItem = cartCaptor.getValue().getItems().getFirst();
        assertThat(cartCaptor.getValue().getItems()).hasSize(1);
        assertThat(savedItem.getProductName()).isEqualTo("Monitor");
        assertThat(savedItem.getQuantity()).isEqualTo(5);
        assertThat(savedItem.getUnitPrice()).isEqualByComparingTo("199.99");
        assertThat(cartCaptor.getValue().getTotalAmount()).isEqualByComparingTo("999.95");
    }

    @Test
    void addProductToCart_rejectsNonPositiveQuantityBeforeCallingRepositories() {
        assertThatThrownBy(() -> shoppingCartService.addProductToCart(USER_ID, PRODUCT_ID, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Quantity");

        verifyNoInteractions(productRepository, cartRepository);
    }

    @Test
    void addProductToCart_rejectsMissingProduct() {
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> shoppingCartService.addProductToCart(USER_ID, PRODUCT_ID, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Product not found");

        verify(productRepository).findById(PRODUCT_ID);
        verifyNoInteractions(cartRepository);
    }

    @Test
    void addProductToCart_rejectsQuantityThatExceedsStock() {
        Product product = product(PRODUCT_ID, "Laptop", "1000.00", 4);
        ShoppingCart cart = new ShoppingCart(USER_ID);

        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));

        assertThatThrownBy(() -> shoppingCartService.addProductToCart(USER_ID, PRODUCT_ID, 5))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient stock");

        verify(productRepository).findById(PRODUCT_ID);
        verify(cartRepository).findByUserId(USER_ID);
        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    @Test
    void updateProductQuantity_updatesQuantityAndRefreshesCurrentPrice() {
        Product product = product(PRODUCT_ID, "Headset Pro", "75.00", 10);
        ShoppingCart cart = cartWithItem(USER_ID, PRODUCT_ID, "Headset", "60.00", 2);

        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        shoppingCartService.updateProductQuantity(USER_ID, PRODUCT_ID, 4);

        ArgumentCaptor<ShoppingCart> cartCaptor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).findByUserId(USER_ID);
        verify(productRepository).findById(PRODUCT_ID);
        verify(cartRepository).save(cartCaptor.capture());

        CartItem savedItem = cartCaptor.getValue().getItems().getFirst();
        assertThat(savedItem.getProductName()).isEqualTo("Headset Pro");
        assertThat(savedItem.getQuantity()).isEqualTo(4);
        assertThat(savedItem.getUnitPrice()).isEqualByComparingTo("75.00");
        assertThat(cartCaptor.getValue().getTotalAmount()).isEqualByComparingTo("300.00");
    }

    @Test
    void updateProductQuantity_rejectsNonPositiveQuantityBeforeCallingRepositories() {
        assertThatThrownBy(() -> shoppingCartService.updateProductQuantity(USER_ID, PRODUCT_ID, -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Quantity");

        verifyNoInteractions(productRepository, cartRepository);
    }

    @Test
    void updateProductQuantity_rejectsMissingCart() {
        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> shoppingCartService.updateProductQuantity(USER_ID, PRODUCT_ID, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Cart not found");

        verify(cartRepository).findByUserId(USER_ID);
        verifyNoInteractions(productRepository);
        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    @Test
    void updateProductQuantity_rejectsProductThatIsNotInCart() {
        Product product = product(PRODUCT_ID, "SSD", "90.00", 5);
        ShoppingCart cart = new ShoppingCart(USER_ID);

        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));

        assertThatThrownBy(() -> shoppingCartService.updateProductQuantity(USER_ID, product.getId(), 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Product is not in cart");

        verify(cartRepository).findByUserId(USER_ID);
        verifyNoInteractions(productRepository);
        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    @Test
    void updateProductQuantity_rejectsDeletedProductThatStillExistsInCart() {
        ShoppingCart cart = cartWithItem(USER_ID, PRODUCT_ID, "Old Item", "10.00", 1);

        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> shoppingCartService.updateProductQuantity(USER_ID, PRODUCT_ID, 2))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Product not found");

        verify(cartRepository).findByUserId(USER_ID);
        verify(productRepository).findById(PRODUCT_ID);
        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    @Test
    void updateProductQuantity_rejectsQuantityThatExceedsReducedStockAfterAnotherPurchase() {
        Product productAfterConcurrentPurchase = product(PRODUCT_ID, "Camera", "500.00", 4);
        ShoppingCart cart = cartWithItem(USER_ID, PRODUCT_ID, "Camera", "500.00", 5);

        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(productAfterConcurrentPurchase));

        assertThatThrownBy(() -> shoppingCartService.updateProductQuantity(USER_ID, PRODUCT_ID, 7))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient stock");

        verify(cartRepository).findByUserId(USER_ID);
        verify(productRepository).findById(PRODUCT_ID);
        verify(cartRepository, never()).save(any(ShoppingCart.class));
        assertThat(cart.getItems().getFirst().getQuantity()).isEqualTo(5);
    }

    @Test
    void removeProductFromCart_removesExistingItem() {
        Product product = product(PRODUCT_ID, "USB-C Cable", "12.00", 20);
        ShoppingCart cart = cartWithItem(USER_ID, PRODUCT_ID, "USB-C Cable", "12.00", 2);

        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        shoppingCartService.removeProductFromCart(USER_ID, PRODUCT_ID);

        ArgumentCaptor<ShoppingCart> cartCaptor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).findByUserId(USER_ID);
        verify(productRepository).findById(PRODUCT_ID);
        verify(cartRepository).save(cartCaptor.capture());

        assertThat(cartCaptor.getValue().getItems()).isEmpty();
        assertThat(cartCaptor.getValue().getTotalAmount()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void removeProductFromCart_removesStaleItemWhenProductWasDeletedFromCatalog() {
        ShoppingCart cart = cartWithItem(USER_ID, PRODUCT_ID, "Discontinued Item", "49.00", 1);

        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        shoppingCartService.removeProductFromCart(USER_ID, PRODUCT_ID);

        ArgumentCaptor<ShoppingCart> cartCaptor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).findByUserId(USER_ID);
        verify(productRepository).findById(PRODUCT_ID);
        verify(cartRepository).save(cartCaptor.capture());

        assertThat(cartCaptor.getValue().getItems()).isEmpty();
    }

    @Test
    void removeProductFromCart_rejectsMissingCart() {
        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> shoppingCartService.removeProductFromCart(USER_ID, PRODUCT_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Cart not found");

        verify(cartRepository).findByUserId(USER_ID);
        verifyNoInteractions(productRepository);
        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    @Test
    void removeProductFromCart_rejectsItemThatIsNotInCart() {
        Product product = product(PRODUCT_ID, "Dock", "89.00", 3);
        ShoppingCart cart = new ShoppingCart(USER_ID);

        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> shoppingCartService.removeProductFromCart(USER_ID, PRODUCT_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Product is not in cart");

        verify(cartRepository).findByUserId(USER_ID);
        verify(productRepository).findById(PRODUCT_ID);
        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    private Product product(Long id, String name, String price, int stockQuantity) {
        return new Product(id, name, new BigDecimal(price), stockQuantity);
    }

    private ShoppingCart cartWithItem(Long userId, Long productId, String productName, String price, int quantity) {
        ShoppingCart cart = new ShoppingCart(userId);
        cart.getItems().add(new CartItem(productId, productName, new BigDecimal(price), quantity));
        return cart;
    }
}

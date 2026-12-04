package com.restomanager.restaurant_service.service;

import com.restomanager.restaurant_service.dto.CreateProductRequest;
import com.restomanager.restaurant_service.dto.ProductResponse;
import com.restomanager.restaurant_service.dto.UpdateStockRequest;
import com.restomanager.restaurant_service.entity.Category;
import com.restomanager.restaurant_service.entity.Product;
import com.restomanager.restaurant_service.repository.CategoryRepository;
import com.restomanager.restaurant_service.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MenuServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private MenuService menuService;

    @Test
    void createProduct_shouldCalculateVatAndStockAlertCorrectly() {
        UUID catId = UUID.randomUUID();
        Category category = Category.builder().id(catId).name("Plats").displayOrder(1).build();
        CreateProductRequest request = new CreateProductRequest(
                "Steak frites", "Sauce béarnaise", new BigDecimal("20.00"), new BigDecimal("12.00"), catId, 4, 5
        );

        when(categoryRepository.findById(catId)).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(UUID.randomUUID());
            return p;
        });

        ProductResponse response = menuService.createProduct(request);

        assertThat(response.priceInclVat()).isEqualByComparingTo("22.40");
        assertThat(response.isAvailable()).isTrue();
        assertThat(response.stockQuantity()).isEqualTo(4);
        assertThat(response.minStockThreshold()).isEqualTo(5);
        assertThat(response.lowStock()).isTrue();
    }

    @Test
    void adjustStock_shouldDeduceQuantityAndTriggerAlertWhenThresholdReached() {
        UUID prodId = UUID.randomUUID();
        Category category = Category.builder().id(UUID.randomUUID()).name("Boissons").displayOrder(2).build();
        Product product = Product.builder()
                .id(prodId)
                .name("Jus de pomme")
                .priceExclVat(new BigDecimal("3.00"))
                .vatRate(new BigDecimal("21.00"))
                .isAvailable(true)
                .stockQuantity(7)
                .minStockThreshold(5)
                .category(category)
                .build();

        when(productRepository.findById(prodId)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductResponse afterSale = menuService.adjustStock(prodId, -2);

        assertThat(afterSale.stockQuantity()).isEqualTo(5);
        assertThat(afterSale.lowStock()).isTrue();
        assertThat(afterSale.isAvailable()).isTrue();

        ProductResponse emptyStock = menuService.updateStock(prodId, new UpdateStockRequest(0, 5));
        assertThat(emptyStock.stockQuantity()).isEqualTo(0);
        assertThat(emptyStock.isAvailable()).isFalse();
    }
}
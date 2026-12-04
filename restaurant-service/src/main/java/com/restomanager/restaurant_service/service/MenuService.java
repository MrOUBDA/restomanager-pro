package com.restomanager.restaurant_service.service;

import com.restomanager.restaurant_service.dto.*;
import com.restomanager.restaurant_service.entity.*;
import com.restomanager.restaurant_service.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MenuService {
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public List<Category> getAllCategories() {
        return categoryRepository.findAllByOrderByDisplayOrderAsc();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {
        return productRepository.findAllByOrderByNameAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ProductResponse createProduct(CreateProductRequest request) {
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new IllegalArgumentException("Catégorie introuvable"));

        int initialStock = request.stockQuantity() != null ? request.stockQuantity() : 50;
        int minThreshold = request.minStockThreshold() != null ? request.minStockThreshold() : 5;

        Product product = Product.builder()
                .name(request.name())
                .description(request.description())
                .priceExclVat(request.priceExclVat())
                .vatRate(request.vatRate())
                .isAvailable(initialStock > 0)
                .stockQuantity(initialStock)
                .minStockThreshold(minThreshold)
                .category(category)
                .build();

        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse toggleAvailability(UUID productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Produit introuvable"));
        boolean nextState = !product.getIsAvailable();
        if (nextState && product.getStockQuantity() <= 0) {
            throw new IllegalStateException("Impossible de remettre en vente un produit dont le stock est à 0.");
        }
        product.setIsAvailable(nextState);
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateStock(UUID productId, UpdateStockRequest request) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Produit introuvable"));
        product.setStockQuantity(request.stockQuantity());
        product.setMinStockThreshold(request.minStockThreshold());
        product.setIsAvailable(request.stockQuantity() > 0);
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse adjustStock(UUID productId, int delta) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Produit introuvable"));
        int updatedStock = product.getStockQuantity() + delta;
        if (updatedStock < 0) {
            throw new IllegalStateException("Stock insuffisant pour '" + product.getName() + "' (disponible : " + product.getStockQuantity() + ")");
        }
        product.setStockQuantity(updatedStock);
        product.setIsAvailable(updatedStock > 0);
        return toResponse(productRepository.save(product));
    }

    private ProductResponse toResponse(Product p) {
        BigDecimal vatMultiplier = BigDecimal.ONE.add(
                p.getVatRate().divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP)
        );
        BigDecimal priceInclVat = p.getPriceExclVat().multiply(vatMultiplier).setScale(2, RoundingMode.HALF_UP);
        int stock = p.getStockQuantity() != null ? p.getStockQuantity() : 0;
        int threshold = p.getMinStockThreshold() != null ? p.getMinStockThreshold() : 5;
        boolean lowStock = stock <= threshold;

        return new ProductResponse(
                p.getId(),
                p.getName(),
                p.getDescription(),
                p.getPriceExclVat(),
                p.getVatRate(),
                priceInclVat,
                p.getIsAvailable(),
                stock,
                threshold,
                lowStock,
                p.getCategory().getId(),
                p.getCategory().getName()
        );
    }
}
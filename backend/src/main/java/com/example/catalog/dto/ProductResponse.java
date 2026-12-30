package com.example.catalog.dto;

import com.example.catalog.model.Category;
import com.example.catalog.model.Product;

public record ProductResponse(String id, String name, Category category, int priceCents) {
    public static ProductResponse from(Product product) {
        return new ProductResponse(product.id(), product.name(), product.category(), product.priceCents());
    }
}

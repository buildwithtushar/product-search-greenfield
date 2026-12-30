package com.example.catalog.model;

import java.util.Locale;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("products")
@CompoundIndexes({
        @CompoundIndex(name = "active_name_id", def = "{'active': 1, 'nameKey': 1, '_id': 1}"),
        @CompoundIndex(name = "active_category_name_id", def = "{'active': 1, 'category': 1, 'nameKey': 1, '_id': 1}")
})
public record Product(
        @Id
        String id,
        String name,
        String nameKey,
        Category category,
        int priceCents,
        boolean active) {

    public static Product create(String id, String name, Category category, int priceCents, boolean active) {
        return new Product(id, name, normalizeName(name), category, priceCents, active);
    }

    public static String normalizeName(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }
}

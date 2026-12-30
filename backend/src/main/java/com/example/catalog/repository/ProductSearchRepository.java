package com.example.catalog.repository;

import com.example.catalog.model.Category;
import com.example.catalog.model.Product;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

public interface ProductSearchRepository extends MongoRepository<Product, String> {

    String ACTIVE_PREFIX = "{ 'active': true, 'nameKey': { '$regex': ?0 } }";
    String ACTIVE_CATEGORY_PREFIX = "{ 'active': true, 'category': ?1, 'nameKey': { '$regex': ?0 } }";

    List<Product> findByActiveTrue(Pageable pageable);

    List<Product> findByActiveTrueAndCategory(Category category, Pageable pageable);

    long countByActiveTrue();

    long countByActiveTrueAndCategory(Category category);

    @Query(ACTIVE_PREFIX)
    List<Product> findActiveByPrefix(String pattern, Pageable pageable);

    @Query(ACTIVE_CATEGORY_PREFIX)
    List<Product> findActiveByCategoryAndPrefix(String pattern, Category category, Pageable pageable);

    @Query(value = ACTIVE_PREFIX, count = true)
    long countActiveByPrefix(String pattern);

    @Query(value = ACTIVE_CATEGORY_PREFIX, count = true)
    long countActiveByCategoryAndPrefix(String pattern, Category category);

    default List<Product> findPage(String query, Category category, Pageable pageable) {
        if (query.isEmpty()) {
            return category == null ? findByActiveTrue(pageable) : findByActiveTrueAndCategory(category, pageable);
        }
        String pattern = prefixPattern(query);
        return category == null ? findActiveByPrefix(pattern, pageable)
                : findActiveByCategoryAndPrefix(pattern, category, pageable);
    }

    default long countMatches(String query, Category category) {
        if (query.isEmpty()) {
            return category == null ? countByActiveTrue() : countByActiveTrueAndCategory(category);
        }
        String pattern = prefixPattern(query);
        return category == null ? countActiveByPrefix(pattern) : countActiveByCategoryAndPrefix(pattern, category);
    }

    private static String prefixPattern(String value) {
        var escaped = new StringBuilder("^");
        for (char c : value.toCharArray()) {
            if ("\\\\.^$|?*+()[]{}".indexOf(c) >= 0) {
                escaped.append('\\');
            }
            escaped.append(c);
        }
        return escaped.toString();
    }
}

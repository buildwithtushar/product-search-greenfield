package com.example.catalog.service;

import com.example.catalog.dto.ProductResponse;
import com.example.catalog.dto.SearchResponse;
import com.example.catalog.model.Category;
import com.example.catalog.model.Product;
import com.example.catalog.repository.ProductSearchRepository;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class ProductSearchService {
    private static final Logger log = LoggerFactory.getLogger(ProductSearchService.class);
    private final ProductSearchRepository repository;

    public ProductSearchService(ProductSearchRepository repository) {
        this.repository = repository;
    }

    public SearchResponse search(String q, String category, String page, String size) {
        SearchParameters parameters = SearchParameters.parse(q, category, page, size);
        long started = System.nanoTime();
        var pageable = PageRequest.of(parameters.page(), parameters.size(), Sort.by("nameKey", "id"));
        var items = repository.findPage(parameters.query(), parameters.category(), pageable)
                .stream().map(ProductResponse::from).toList();
        long total = repository.countMatches(parameters.query(), parameters.category());
        long totalPages = total == 0 ? 0 : 1 + (total - 1) / parameters.size();
        log.info("Product search completed status=200 queryLength={} category={} page={} size={} returned={} total={} durationMs={}",
                parameters.query().length(), parameters.category() == null ? "ALL" : parameters.category(),
                parameters.page(), parameters.size(), items.size(), total,
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
        return new SearchResponse(items, parameters.page(), parameters.size(), total, totalPages);
    }

    public record SearchParameters(String query, Category category, int page, int size) {
        public static SearchParameters parse(String q, String category, String page, String size) {
            String trimmed = q == null ? "" : q.trim();
            if (trimmed.length() > 80 || trimmed.indexOf('\0') >= 0) {
                throw new InvalidSearchException("q must be at most 80 characters and contain no null characters");
            }
            String categoryValue = category == null ? "" : category.trim();
            Category parsedCategory = null;
            if (!categoryValue.isEmpty()) {
                try {
                    parsedCategory = Category.valueOf(categoryValue);
                } catch (IllegalArgumentException ex) {
                    throw new InvalidSearchException("category must be TOOLS, OFFICE or ELECTRONICS");
                }
            }
            int parsedPage = parseInteger(page, 0, "page");
            int parsedSize = parseInteger(size, 20, "size");
            if (parsedPage < 0 || parsedPage > 1000) {
                throw new InvalidSearchException("page must be between 0 and 1000");
            }
            if (parsedSize < 1 || parsedSize > 100) {
                throw new InvalidSearchException("size must be between 1 and 100");
            }
            return new SearchParameters(Product.normalizeName(trimmed), parsedCategory, parsedPage, parsedSize);
        }

        private static int parseInteger(String value, int defaultValue, String name) {
            if (value == null) {
                return defaultValue;
            }
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException ex) {
                throw new InvalidSearchException(name + " must be an integer");
            }
        }

        public long offset() {
            return (long) page * size;
        }
    }

    public static class InvalidSearchException extends RuntimeException {
        public InvalidSearchException(String message) {
            super(message);
        }
    }
}

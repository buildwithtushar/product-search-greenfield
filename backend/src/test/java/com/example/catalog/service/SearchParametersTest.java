package com.example.catalog.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.catalog.model.Category;
import com.example.catalog.service.ProductSearchService.InvalidSearchException;
import com.example.catalog.service.ProductSearchService.SearchParameters;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SearchParametersTest {
    @Test
    void normalizesAndAppliesDefaults() {
        var parameters = SearchParameters.parse("  ALPHA  ", " TOOLS ", null, null);
        assertThat(parameters.query()).isEqualTo("alpha");
        assertThat(parameters.category()).isEqualTo(Category.TOOLS);
        assertThat(parameters.page()).isZero();
        assertThat(parameters.size()).isEqualTo(20);
        assertThat(SearchParameters.parse(null, " ", null, null).query()).isEmpty();
    }

    @Test
    void acceptsInclusiveBoundsAndComputesOffset() {
        var parameters = SearchParameters.parse("a".repeat(80), null, "1000", "100");
        assertThat(parameters.offset()).isEqualTo(100_000L);
    }

    @ParameterizedTest
    @CsvSource({
            "TOOLSX, 0, 20", "tools, 0, 20", "TOOLS, -1, 20",
            "TOOLS, 1001, 20", "TOOLS, 0, 0", "TOOLS, 0, 101",
            "TOOLS, abc, 20", "TOOLS, 0, abc", "TOOLS, 999999999999, 20"
    })
    void rejectsInvalidParameters(String category, String page, String size) {
        assertThatThrownBy(() -> SearchParameters.parse("alpha", category, page, size))
                .isInstanceOf(InvalidSearchException.class);
    }

    @Test
    void rejectsOverlongQuery() {
        assertThatThrownBy(() -> SearchParameters.parse("a".repeat(81), null, null, null))
                .isInstanceOf(InvalidSearchException.class);
    }
}

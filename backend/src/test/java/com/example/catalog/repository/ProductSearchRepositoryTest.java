package com.example.catalog.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.catalog.model.Category;
import com.example.catalog.model.Product;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@DataMongoTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ProductSearchRepositoryTest {
    private static final String DATABASE = "catalog_test_" + UUID.randomUUID().toString().replace("-", "");

    @Autowired ProductSearchRepository repository;
    @Autowired MongoTemplate mongo;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", () -> "mongodb://127.0.0.1:27017/" + DATABASE);
    }

    @BeforeAll
    void seed() {
        mongo.insert(List.of(
                Product.create("1", "Alpha Drill", Category.TOOLS, 100, true),
                Product.create("2", "Alpha Drill", Category.TOOLS, 200, true),
                Product.create("3", "Alpha Notebook", Category.OFFICE, 300, true),
                Product.create("4", "Alpha Hidden", Category.TOOLS, 400, false),
                Product.create("5", "A+B Adapter", Category.ELECTRONICS, 500, true),
                Product.create("6", "AB Adapter", Category.ELECTRONICS, 600, true)), Product.class);
    }

    @AfterAll
    void removeTestDatabase() {
        var database = mongo.getMongoDatabaseFactory().getMongoDatabase();
        assertThat(database.getName()).isEqualTo(DATABASE).startsWith("catalog_test_");
        database.drop();
    }

    @Test
    void filtersAndPaginatesWithStableOrdering() {
        var page = PageRequest.of(0, 1, Sort.by("nameKey", "id"));
        assertThat(repository.findPage("alpha", Category.TOOLS, page)).extracting(Product::id).containsExactly("1");
        assertThat(repository.findPage("alpha", Category.TOOLS, page.next()))
                .extracting(Product::id).containsExactly("2");
        assertThat(repository.countMatches("alpha", Category.TOOLS)).isEqualTo(2);
        assertThat(repository.countMatches("alpha", null)).isEqualTo(3);
        assertThat(repository.countMatches("", Category.ELECTRONICS)).isEqualTo(2);
        assertThat(repository.findPage("", null, page)).hasSize(1);
    }

    @Test
    void treatsRegexCharactersAsLiteralText() {
        var page = PageRequest.of(0, 10, Sort.by("nameKey", "id"));
        assertThat(repository.findPage("a+b", null, page)).extracting(Product::id).containsExactly("5");
        assertThat(repository.countMatches(".*", null)).isZero();
    }

    @Test
    void createsSearchIndexes() {
        var names = mongo.indexOps(Product.class).getIndexInfo().stream().map(index -> index.getName()).toList();
        assertThat(names).contains("active_name_id", "active_category_name_id");
    }
}

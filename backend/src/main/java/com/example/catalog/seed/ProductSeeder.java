package com.example.catalog.seed;

import com.example.catalog.model.Category;
import com.example.catalog.model.Product;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

@Component
@Profile("local")
@Order(0)
public class ProductSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(ProductSeeder.class);
    private static final int BATCH_SIZE = 1_000;
    public static final int GENERATED_COUNT = 50_000;
    public static final int TOTAL_COUNT = GENERATED_COUNT + 7;
    private final MongoTemplate mongo;

    public ProductSeeder(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public void run(ApplicationArguments args) {
        long count = mongo.getCollection("products").countDocuments();
        if (count == TOTAL_COUNT && hasExpectedFixtures()) {
            log.info("Catalog already contains {} products; seed skipped", count);
            return;
        }
        if (count != 0) {
            log.error("Catalog seed skipped status=invalid-existing-data productCount={}", count);
            throw new IllegalStateException("Catalog contains " + count
                    + " products. Use a fresh local database to seed; existing data was left untouched.");
        }
        log.info("Catalog seed starting expectedProducts={}", TOTAL_COUNT);
        for (int start = 1; start <= GENERATED_COUNT; start += BATCH_SIZE) {
            var batch = new ArrayList<Product>(BATCH_SIZE);
            int end = Math.min(start + BATCH_SIZE, GENERATED_COUNT + 1);
            for (int i = start; i < end; i++) {
                batch.add(generated(i));
            }
            mongo.insert(batch, Product.class);
        }
        mongo.insert(examples(), Product.class);
        log.info("Seeded {} synthetic products", TOTAL_COUNT);
    }

    private boolean hasExpectedFixtures() {
        var fixtures = examples();
        var ids = fixtures.stream().map(Product::id).toList();
        var stored = mongo.find(Query.query(Criteria.where("_id").in(ids)), Product.class);
        return Set.copyOf(stored).equals(Set.copyOf(fixtures));
    }

    public static List<Product> examples() {
        return List.of(
                Product.create("FIX-001", "Alpha Drill", Category.TOOLS, 10_000, true),
                Product.create("FIX-002", "Alpha Drill", Category.TOOLS, 12_000, true),
                Product.create("FIX-003", "Alpha Driver", Category.TOOLS, 8_500, true),
                Product.create("FIX-004", "Alpha Hidden", Category.TOOLS, 7_500, false),
                Product.create("FIX-005", "A+B Adapter", Category.ELECTRONICS, 2_500, true),
                Product.create("FIX-006", "AB Adapter", Category.ELECTRONICS, 2_800, true),
                Product.create("FIX-007", "Alpha Notebook", Category.OFFICE, 1_500, true));
    }

    public static Product generated(int number) {
        if (number < 1 || number > GENERATED_COUNT) {
            throw new IllegalArgumentException("Generated product number out of range");
        }
        String suffix = String.format(Locale.ROOT, "%05d", number);
        Category category = Category.values()[(number - 1) % Category.values().length];
        return Product.create("ITEM-" + suffix, "Item " + suffix, category,
                100 + (number * 37 % 100_000), number % 10 != 0);
    }
}

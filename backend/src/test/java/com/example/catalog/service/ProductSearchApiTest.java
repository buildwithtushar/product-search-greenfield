package com.example.catalog.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.catalog.seed.ProductSeeder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ProductSearchApiTest {
    private static final String DATABASE = "catalog_test_" + UUID.randomUUID().toString().replace("-", "");
    private static final byte[] KEY = "test-only-signing-key-at-least-32-bytes".getBytes(StandardCharsets.UTF_8);
    private static final String ISSUER = "codewalnut-catalog";

    @Autowired MockMvc mvc;
    @Autowired MongoTemplate mongo;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", () -> "mongodb://127.0.0.1:27017/" + DATABASE);
        registry.add("catalog.security.jwt-secret", () -> Base64.getEncoder().encodeToString(KEY));
    }

    @BeforeAll
    void seedFixtures() {
        mongo.insert(ProductSeeder.examples(), com.example.catalog.model.Product.class);
    }

    @AfterAll
    void removeTestDatabase() {
        var database = mongo.getMongoDatabaseFactory().getMongoDatabase();
        assertThat(database.getName()).isEqualTo(DATABASE).startsWith("catalog_test_");
        database.drop();
    }

    @Test
    void filtersActiveProductsAndOrdersDuplicateNamesById() throws Exception {
        mvc.perform(search().param("q", " ALPHA ").param("category", "TOOLS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.items[0].id").value("FIX-001"))
                .andExpect(jsonPath("$.items[1].id").value("FIX-002"))
                .andExpect(jsonPath("$.items[2].id").value("FIX-003"))
                .andExpect(jsonPath("$.items[0].nameKey").doesNotExist())
                .andExpect(jsonPath("$.items[0].active").doesNotExist());
        mvc.perform(search().param("q", "alpha"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(4));
    }

    @Test
    void treatsRegexCharactersLiterallyAndCombinesCategory() throws Exception {
        mvc.perform(search().param("q", "A+B"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].id").value("FIX-005"));
        mvc.perform(search().param("q", ".*"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.totalPages").value(0));
        mvc.perform(search().param("q", "alpha").param("category", "OFFICE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value("FIX-007"))
                .andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void paginatesInMongoAndKeepsExactTotalForOutOfRangePages() throws Exception {
        for (int page = 0; page < 3; page++) {
            var request = search().param("q", "alpha").param("category", "TOOLS")
                    .param("size", "2").param("page", Integer.toString(page));
            var result = mvc.perform(request).andExpect(status().isOk())
                    .andExpect(jsonPath("$.total").value(3))
                    .andExpect(jsonPath("$.totalPages").value(2));
            if (page == 0) {
                result.andExpect(jsonPath("$.items[0].id").value("FIX-001"))
                        .andExpect(jsonPath("$.items[1].id").value("FIX-002"));
            } else if (page == 1) {
                result.andExpect(jsonPath("$.items[0].id").value("FIX-003"));
            } else {
                result.andExpect(jsonPath("$.items").isEmpty());
            }
        }
    }

    @Test
    void rejectsInvalidInputWithBadRequest() throws Exception {
        for (var request : List.of(search().param("page", "-1"), search().param("page", "1001"),
                search().param("size", "0"), search().param("size", "101"),
                search().param("size", "abc"), search().param("category", "TO"),
                search().param("q", "a".repeat(81)))) {
            mvc.perform(request).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void logsSearchAndRejectionsWithoutCredentials(CapturedOutput output) throws Exception {
        String viewerToken = token("VIEWER", ISSUER, false, KEY);
        mvc.perform(get("/api/v1/products/search").param("q", "private-search-text")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isOk());
        mvc.perform(search().param("size", "0")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/products/search")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/products/search").header("Authorization", "Bearer " + token("OTHER", ISSUER, false, KEY)))
                .andExpect(status().isForbidden());
        assertThat(output.getAll())
                .contains("Product search completed status=200", "Product search rejected status=400",
                        "HTTP authentication rejected status=401 route=product-search",
                        "HTTP access denied status=403 route=product-search")
                .doesNotContain(viewerToken, "private-search-text");
    }

    @Test
    void verifiesSignatureIssuerExpiryAndRoles() throws Exception {
        mvc.perform(get("/api/v1/products/search")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/products/search").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/products/search").header("Authorization", "Bearer " + token("VIEWER", "wrong", false, KEY)))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/products/search").header("Authorization", "Bearer " + token("VIEWER", ISSUER, true, KEY)))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/products/search").header("Authorization", "Bearer "
                        + token("VIEWER", ISSUER, false, "different-test-signing-key-at-least-32-bytes".getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/products/search").header("Authorization", "Bearer " + token("OTHER", ISSUER, false, KEY)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/products/search").header("Authorization", "Bearer " + token("ADMIN", ISSUER, false, KEY)))
                .andExpect(status().isOk());
    }

    private MockHttpServletRequestBuilder search() {
        return get("/api/v1/products/search").header("Authorization", "Bearer " + token("VIEWER", ISSUER, false, KEY));
    }

    private String token(String role, String issuer, boolean expired, byte[] key) {
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder().issuer(issuer).subject("test-user")
                .issuedAt(expired ? now.minusSeconds(600) : now)
                .expiresAt(expired ? now.minusSeconds(1) : now.plusSeconds(1800))
                .claim("roles", List.of(role)).build();
        return new NimbusJwtEncoder(new ImmutableSecret<>(key))
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}

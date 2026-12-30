package com.example.catalog.controller;

import com.example.catalog.dto.SearchResponse;
import com.example.catalog.service.ProductSearchService;
import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductSearchService search;
    private final ApplicationAvailability availability;

    public ProductController(ProductSearchService search, ApplicationAvailability availability) {
        this.search = search;
        this.availability = availability;
    }

    @GetMapping("/search")
    public ResponseEntity<SearchResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String size) {
        if (availability.getReadinessState() != ReadinessState.ACCEPTING_TRAFFIC) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Catalog is starting");
        }
        return new ResponseEntity<>(search.search(q, category, page, size), HttpStatus.OK);
    }
}

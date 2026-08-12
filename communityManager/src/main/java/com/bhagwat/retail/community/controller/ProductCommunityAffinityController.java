package com.bhagwat.retail.community.controller;

import com.bhagwat.retail.community.entity.CommunityProductCatalogDocument;
import com.bhagwat.retail.community.entity.CommunityProductMapping;
import com.bhagwat.retail.community.entity.CommunityProductId;
import com.bhagwat.retail.community.entity.ProductCommunityAffinityDocument;
import com.bhagwat.retail.community.entity.ProductCommunityAffinityDocument.AffinityTier;
import com.bhagwat.retail.community.entity.ProductCommunityAffinityDocument.CommunityMatch;
import com.bhagwat.retail.community.repository.CommunityProductCatalogSearchRepository;
import com.bhagwat.retail.community.repository.CommunityProductMappingRepository;
import com.bhagwat.retail.community.service.ProductCommunityAffinityEngine;
import com.bhagwat.retail.community.service.SearchKeyWordService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;

/**
 * REST API for querying pre-computed product-community keyword affinities.
 *
 * Endpoints:
 *   GET  /api/community/affinity/product/{productId}  → tiered affinity for one product
 *   GET  /api/community/affinity/seller/{sellerId}    → all affinities for a seller's products
 *   POST /api/community/affinity/backfill             → backfill products that missed Kafka events
 */
@RestController
@RequestMapping("/api/community/affinity")
@RequiredArgsConstructor
@Slf4j
public class ProductCommunityAffinityController {

    private final ProductCommunityAffinityEngine affinityEngine;
    private final CommunityProductCatalogSearchRepository catalogSearchRepository;
    private final CommunityProductMappingRepository mappingRepository;
    private final SearchKeyWordService searchKeyWordService;

    @GetMapping("/product/{productId}")
    public ResponseEntity<ProductCommunityAffinityDocument> getProductAffinity(
            @PathVariable String productId) {
        return affinityEngine.getAffinity(productId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/seller/{sellerId}")
    public ResponseEntity<List<ProductCommunityAffinityDocument>> getSellerAffinities(
            @PathVariable String sellerId) {
        List<ProductCommunityAffinityDocument> affinities = affinityEngine.getAffinitiesBySeller(sellerId);
        return ResponseEntity.ok(affinities);
    }

    /**
     * Backfill products that were created while communityManager was down or
     * before the Kafka consumer was fixed. Accepts a batch of products and:
     *   1. Indexes each in Elasticsearch (community_products)
     *   2. Computes affinity (MongoDB) + upserts CommunityProductMapping (PostgreSQL)
     *   3. Registers keywords in Redis
     *
     * Call from inventoryService or a migration script:
     *   POST /api/community/affinity/backfill
     *   Body: [{ "productId": "...", "productName": "...", "sellerId": "...", "keywords": [...] }]
     */
    @PostMapping("/backfill")
    @Transactional
    public ResponseEntity<Map<String, Object>> backfillProducts(@RequestBody List<BackfillProduct> products) {
        int indexed = 0, affinityComputed = 0, mappingsCreated = 0;

        for (BackfillProduct p : products) {
            if (p.getProductId() == null || p.getKeywords() == null || p.getKeywords().isEmpty()) {
                continue;
            }

            try {
                // 1. Upsert into Elasticsearch
                CommunityProductCatalogDocument doc = catalogSearchRepository
                        .findByProductId(p.getProductId())
                        .orElse(CommunityProductCatalogDocument.builder()
                                .productId(p.getProductId())
                                .createdAt(Instant.now())
                                .build());
                doc.setProductName(p.getProductName());
                doc.setSellerId(p.getSellerId());
                doc.setKeywords(p.getKeywords());
                catalogSearchRepository.save(doc);
                indexed++;

                // 2. Register keywords in Redis
                searchKeyWordService.createSearchKey(new ArrayList<>(p.getKeywords()));

                // 3. Compute affinity + persist MongoDB + upsert mappings
                ProductCommunityAffinityDocument affinity = affinityEngine.computeAndStore(
                        p.getProductId(), p.getSellerId(), p.getProductName(), p.getKeywords());
                if (affinity != null) {
                    affinityComputed++;
                    // Upsert PostgreSQL mappings
                    if (affinity.getAffinityTiers() != null) {
                        int totalKw = affinity.getProductKeywords().size();
                        for (AffinityTier tier : affinity.getAffinityTiers()) {
                            for (CommunityMatch match : tier.getCommunities()) {
                                CommunityProductId id = new CommunityProductId(match.getCommunityId(), p.getProductId());
                                CommunityProductMapping mapping = mappingRepository.findById(id)
                                        .orElseGet(() -> new CommunityProductMapping(id, 0.0));
                                mapping.setKeywordOverlapCount(tier.getMatchCount());
                                mapping.setTotalProductKeywords(totalKw);
                                mapping.recomputeScore();
                                mappingRepository.save(mapping);
                                mappingsCreated++;
                            }
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("Backfill failed for product {}: {}", p.getProductId(), e.getMessage());
            }
        }

        log.info("Backfill completed: {} products indexed, {} affinities computed, {} mappings created",
                indexed, affinityComputed, mappingsCreated);

        return ResponseEntity.ok(Map.of(
                "productsIndexed", String.valueOf(indexed),
                "affinityComputed", String.valueOf(affinityComputed),
                "mappingsCreated", String.valueOf(mappingsCreated)
        ));
    }

    @Data
    public static class BackfillProduct {
        private String productId;
        private String productName;
        private String sellerId;
        private Set<String> keywords;
    }
}

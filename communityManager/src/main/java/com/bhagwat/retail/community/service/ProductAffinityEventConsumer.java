package com.bhagwat.retail.community.service;

import com.bhagwat.retail.community.entity.CommunityProductMapping;
import com.bhagwat.retail.community.entity.CommunityProductId;
import com.bhagwat.retail.community.entity.ProductCommunityAffinityDocument;
import com.bhagwat.retail.community.entity.ProductCommunityAffinityDocument.AffinityTier;
import com.bhagwat.retail.community.entity.ProductCommunityAffinityDocument.CommunityMatch;
import com.bhagwat.retail.community.repository.CommunityProductMappingRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Kafka consumer that listens to product-created-topic and triggers:
 *   1. Product-Community Affinity computation (MongoDB document with tiered keyword matches)
 *   2. CommunityProductMapping upsert (JPA/PostgreSQL for weighted scoring used by product feed)
 *
 * This is separate from ProductEventConsumer (which syncs to Elasticsearch) to maintain
 * single-responsibility and allow independent scaling/failure handling.
 *
 * Consumer group: community-affinity-group (independent from community-product-sync-group)
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ProductAffinityEventConsumer {

    private final ProductCommunityAffinityEngine affinityEngine;
    private final CommunityProductMappingRepository mappingRepository;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "product-created-topic",
            groupId = "community-affinity-group"
    )
    public void onProductCreated(String rawMessage) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> envelope = objectMapper.readValue(rawMessage, Map.class);

            // The product is inside the KafkaEventEnvelope: envelope.payload.product
            @SuppressWarnings("unchecked")
            Map<String, Object> product = (Map<String, Object>) envelope.get("product");
            if (product == null) {
                // Check inside payload (KafkaEventEnvelope wrapping)
                @SuppressWarnings("unchecked")
                Map<String, Object> payload = (Map<String, Object>) envelope.get("payload");
                if (payload != null) {
                    //noinspection unchecked
                    product = (Map<String, Object>) payload.get("product");
                }
            }
            if (product == null) {
                log.warn("[AffinityConsumer] No 'product' field in event — skipping");
                return;
            }

            String productId = (String) product.get("productId");
            String productName = (String) product.get("productName");
            String sellerId = (String) product.get("sellerId");
            @SuppressWarnings("unchecked")
            Collection<String> keywords = (Collection<String>) product.get("keywords");
            // inventoryService uses "searchKeys" as field name — fall back to that
            if (keywords == null || keywords.isEmpty()) {
                @SuppressWarnings("unchecked")
                Collection<String> searchKeys = (Collection<String>) product.get("searchKeys");
                keywords = searchKeys;
            }

            if (productId == null || keywords == null || keywords.isEmpty()) {
                log.warn("[AffinityConsumer] Product {} has no keywords — skipping affinity", productId);
                return;
            }

            Set<String> keywordSet = new LinkedHashSet<>(keywords);

            // 1. Compute and persist the tiered affinity document (MongoDB)
            ProductCommunityAffinityDocument affinity = affinityEngine.computeAndStore(
                    productId, sellerId, productName, keywordSet);

            if (affinity == null) return;

            // 2. Upsert CommunityProductMappings (PostgreSQL) for each matched community
            upsertProductMappings(affinity);

            log.info("[AffinityConsumer] Processed product {} — {} communities matched across {} tiers",
                    productId, affinity.getTotalMatchedCommunities(),
                    affinity.getAffinityTiers() != null ? affinity.getAffinityTiers().size() : 0);

        } catch (Exception e) {
            log.error("[AffinityConsumer] Failed to process product-created event: {}", e.getMessage(), e);
        }
    }

    /**
     * Upsert CommunityProductMapping rows for each community that has at least 1 keyword match.
     * This populates the relational table used by CommunityProductAffinityService for
     * user-facing product feeds (ranked by weighted score).
     */
    @Transactional
    private void upsertProductMappings(ProductCommunityAffinityDocument affinity) {
        if (affinity.getAffinityTiers() == null) return;

        int totalProductKeywords = affinity.getProductKeywords().size();

        for (AffinityTier tier : affinity.getAffinityTiers()) {
            for (CommunityMatch match : tier.getCommunities()) {
                try {
                    CommunityProductId id = new CommunityProductId(match.getCommunityId(), affinity.getProductId());

                    CommunityProductMapping mapping = mappingRepository.findById(id)
                            .orElseGet(() -> new CommunityProductMapping(id, 0.0));

                    mapping.setKeywordOverlapCount(tier.getMatchCount());
                    mapping.setTotalProductKeywords(totalProductKeywords);
                    mapping.recomputeScore();

                    mappingRepository.save(mapping);
                } catch (Exception e) {
                    log.warn("[AffinityConsumer] Failed to upsert mapping for community={} product={}: {}",
                            match.getCommunityId(), affinity.getProductId(), e.getMessage());
                }
            }
        }
    }
}

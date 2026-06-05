package com.bhagwat.retail.community.service;

import com.bhagwat.retail.community.dto.ProductCreatedEventDto;
import com.bhagwat.retail.community.entity.CommunityProductCatalogDocument;
import com.bhagwat.retail.community.repository.CommunityProductCatalogSearchRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;

/**
 * Kafka consumer that listens to product lifecycle events published by inventoryService.
 *
 * On product-created-topic:
 *   1. Upserts a CommunityProductCatalogDocument into Elasticsearch (community_products index)
 *   2. Registers the product's keywords in Redis via SearchKeyWordService
 *      so they appear in community keyword autocomplete
 */
@Service
@RequiredArgsConstructor
public class ProductEventConsumer {

    private final CommunityProductCatalogSearchRepository communityProductCatalogSearchRepository;
    private final SearchKeyWordService searchKeyWordService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "product-created-topic", groupId = "community-product-sync-group")
    public void handleProductCreated(String rawMessage) {
        try {
            ProductCreatedEventDto event = objectMapper.readValue(rawMessage, ProductCreatedEventDto.class);
            if (event.getProduct() == null || event.getProduct().getProductId() == null) {
                System.err.println("[ProductEventConsumer] Skipping malformed product-created event");
                return;
            }

            ProductCreatedEventDto.ProductSummaryDto product = event.getProduct();

            // 1. Upsert into Elasticsearch community product catalog
            CommunityProductCatalogDocument doc = communityProductCatalogSearchRepository
                    .findByProductId(product.getProductId())
                    .orElse(CommunityProductCatalogDocument.builder()
                            .productId(product.getProductId())
                            .createdAt(Instant.now())
                            .build());

            doc.setProductName(product.getProductName());
            doc.setSellerId(product.getSellerId());
            doc.setKeywords(product.getKeywords());
            communityProductCatalogSearchRepository.save(doc);

            // 2. Register keywords in Redis for community keyword autocomplete
            Set<String> keywords = product.getKeywords() != null ? product.getKeywords() : Collections.emptySet();
            if (!keywords.isEmpty()) {
                searchKeyWordService.createSearchKey(new ArrayList<>(keywords));
            }

            System.out.println("[ProductEventConsumer] Synced product " + product.getProductId()
                    + " to Elasticsearch community_products. Keywords: " + keywords.size());

        } catch (Exception e) {
            System.err.println("[ProductEventConsumer] Failed to process product-created event: " + e.getMessage());
        }
    }
}

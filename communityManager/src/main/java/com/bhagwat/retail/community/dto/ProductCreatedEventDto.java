package com.bhagwat.retail.community.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.Set;

/**
 * DTO mirroring the JSON payload of ProductCreatedEvent
 * published by inventoryService on the product-created-topic.
 *
 * The Kafka message is wrapped in a KafkaEventEnvelope:
 *   { "eventType": "...", "payload": { "product": { ... } } }
 *
 * Uses @JsonIgnoreProperties so unknown envelope fields (eventId, source, etc.)
 * are silently discarded during deserialization.
 *
 * Note: inventoryService Product entity uses "searchKeys" as the field name.
 * We accept both "searchKeys" and "keywords" via @JsonAlias for compatibility.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ProductCreatedEventDto {

    /** Direct "product" field — used when envelope is unwrapped before deserialization */
    private ProductSummaryDto product;

    /** Envelope wrapper — the actual event is inside payload.product */
    private PayloadWrapper payload;

    /**
     * Returns the product data regardless of whether it came via
     * direct "product" field or nested "payload.product".
     */
    public ProductSummaryDto getProductResolved() {
        if (product != null) return product;
        if (payload != null && payload.getProduct() != null) return payload.getProduct();
        return null;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PayloadWrapper {
        private ProductSummaryDto product;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ProductSummaryDto {
        private String productId;
        private String productName;
        private String sellerId;

        /**
         * Product keywords for community affinity matching.
         * inventoryService sends this as "searchKeys" — @JsonAlias handles the mapping.
         */
        @JsonAlias("searchKeys")
        private Set<String> keywords;
    }
}

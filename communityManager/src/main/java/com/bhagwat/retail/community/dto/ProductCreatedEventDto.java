package com.bhagwat.retail.community.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.Set;

/**
 * Minimal DTO mirroring the JSON payload of ProductCreatedEvent
 * published by inventoryService on the product-created-topic.
 *
 * Uses @JsonIgnoreProperties so unknown fields from the full Product
 * entity are silently discarded during deserialization.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ProductCreatedEventDto {

    private ProductSummaryDto product;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ProductSummaryDto {
        private String productId;
        private String productName;
        private String sellerId;
        private Set<String> keywords;
    }
}

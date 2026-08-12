package com.bhagwat.retail.community.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * MongoDB document that stores the computed keyword affinity between a product
 * and all communities. Created/updated asynchronously via Kafka when a product
 * is created or updated in sellerService.
 *
 * Structure:
 *   - Product metadata (id, name, seller, keywords)
 *   - Tiered community matches grouped by keyword overlap count (7/7 → 1/7)
 *   - Each tier contains the communities and their missing keywords
 *
 * This enables:
 *   - "Which communities best fit this product?" (seller view)
 *   - "What keywords should a community add to access this product?" (community admin view)
 *   - Fast lookup without real-time computation on every request
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "product_community_affinity")
@CompoundIndex(name = "idx_product_seller", def = "{'productId': 1, 'sellerId': 1}", unique = true)
public class ProductCommunityAffinityDocument {

    @Id
    private String id;

    @Indexed
    private String productId;

    @Indexed
    private String sellerId;

    private String productName;

    /** The product's keywords (from sellerService hashKeys) */
    private Set<String> productKeywords;

    /** Total number of communities that matched at least 1 keyword */
    private int totalMatchedCommunities;

    /**
     * Affinity tiers — ordered from highest match (all keywords) to lowest (1 keyword).
     * Only tiers with at least one community are included.
     */
    private List<AffinityTier> affinityTiers;

    private Instant computedAt;

    private Instant updatedAt;

    /**
     * A single tier representing communities that share exactly N keywords with the product.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AffinityTier {

        /** Number of product keywords that matched community keywords */
        private int matchCount;

        /** Number of product keywords the community is missing */
        private int missingCount;

        /** Communities in this tier */
        private List<CommunityMatch> communities;
    }

    /**
     * A single community's match details within a tier.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CommunityMatch {

        private String communityId;

        private String communityName;

        /** The product keywords this community does NOT have */
        private Set<String> missingKeywords;

        /** The product keywords this community DOES have */
        private Set<String> matchedKeywords;
    }
}

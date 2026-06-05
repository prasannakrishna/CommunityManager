package com.bhagwat.retail.community.controller;

import com.bhagwat.retail.community.entity.CommunityProductCatalogDocument;
import com.bhagwat.retail.community.service.CommunityProductAffinityService;
import com.bhagwat.retail.community.service.CommunityProductService;
import com.bhagwat.retail.community.service.RedisService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/community-products")
@RequiredArgsConstructor
public class CommunityProductController {

    private final RedisService redisService;
    private final CommunityProductService communityProductService;
    private final CommunityProductAffinityService affinityService;

    /**
     * Returns all products in the community catalog visible to a customer.
     * Customer must be a member or moderator of at least one community.
     *
     * GET /api/community-products/for-customer/{customerId}
     */
    @GetMapping("/for-customer/{customerId}")
    public ResponseEntity<List<CommunityProductCatalogDocument>> getProductsForCustomer(
            @PathVariable String customerId) {
        return ResponseEntity.ok(communityProductService.getProductsForCustomer(customerId));
    }

    /**
     * Returns products whose keywords overlap with the given set.
     * Use this to show relevant products when a customer browses a community.
     *
     * GET /api/community-products/by-keywords?keywords=jaggery,organic
     */
    @GetMapping("/by-keywords")
    public ResponseEntity<List<CommunityProductCatalogDocument>> getProductsByKeywords(
            @RequestParam Set<String> keywords) {
        return ResponseEntity.ok(communityProductService.getProductsByKeywords(keywords));
    }

    /**
     * Full-text + fuzzy search across productName and keywords.
     * GET /api/community-products/search?q=jaggery
     */
    @GetMapping("/search")
    public ResponseEntity<List<CommunityProductCatalogDocument>> searchProducts(
            @RequestParam String q) {
        return ResponseEntity.ok(communityProductService.searchProducts(q));
    }

    /**
     * Personalised product feed for a user based on all their community keywords.
     *
     * sort=RELEVANCE (default) — products matching the most community keywords first.
     *   How: Elasticsearch bool/should with one term per keyword.
     *        _score = number of matched should clauses → more keyword matches = higher rank.
     *
     * sort=NEWEST — same keyword filter, ordered by createdAt descending.
     *   Shows products most recently added to the community catalog.
     *
     * Pipeline:
     *   1. community_members ES   → user's communityIds
     *   2. community PostgreSQL   → all keywords across those communities
     *   3. community_products ES  → bool/should query, sorted by score or date
     *
     * GET /api/community-products/feed/{userId}?sort=RELEVANCE
     * GET /api/community-products/feed/{userId}?sort=NEWEST
     */
    @GetMapping("/feed/{userId}")
    public ResponseEntity<List<CommunityProductCatalogDocument>> getProductFeed(
            @PathVariable String userId,
            @RequestParam(defaultValue = "RELEVANCE") String sort) {
        return ResponseEntity.ok(communityProductService.getProductFeed(userId, sort));
    }

    /**
     * Returns all products from a specific seller.
     * GET /api/community-products/by-seller/{sellerId}
     */
    @GetMapping("/by-seller/{sellerId}")
    public ResponseEntity<List<CommunityProductCatalogDocument>> getProductsBySeller(
            @PathVariable String sellerId) {
        return ResponseEntity.ok(communityProductService.getProductsBySeller(sellerId));
    }

    /**
     * Get top products for a community by Redis weight score.
     * GET /api/community-products/top-products?communityId=1
     */
    @GetMapping("/top-products")
    public ResponseEntity<List<String>> getTopCommunityProducts(
            @RequestParam("communityId") String communityId) {
        try {
            return ResponseEntity.ok(redisService.getTopProducts(communityId));
        } catch (Exception e) {
            System.err.println("Error retrieving top products: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    /**
     * Set or update a product's weight score for a community in Redis.
     * POST /api/community-products/update-weight
     *   ?communityId=1&productId=PROD-001&weight=10.0
     */
    @PostMapping("/update-weight")
    public ResponseEntity<String> updateProductWeight(
            @RequestParam String communityId,
            @RequestParam String productId,
            @RequestParam double weight) {
        try {
            boolean updated = redisService.createOrUpdateCommunityProductWeight(communityId, productId, weight);
            return ResponseEntity.ok(updated
                    ? "Updated weight for product " + productId + " in community " + communityId
                    : "Product weight not updated");
        } catch (Exception e) {
            System.err.println("Error updating product weight: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("An error occurred while processing the request.");
        }
    }

    /**
     * Get communities matching a product for a specific user.
     * Returns only communities the user belongs to, ranked by affinity score.
     *
     * Called by frontend when user subscribes to a product that matches
     * multiple communities — user picks which community to subscribe through.
     *
     * GET /api/community-products/{productId}/matching-communities?customerId=xxx
     */
    @GetMapping("/{productId}/matching-communities")
    public ResponseEntity<List<Map<String, Object>>> getMatchingCommunities(
            @PathVariable String productId,
            @RequestParam String customerId) {
        return ResponseEntity.ok(affinityService.getMatchingCommunitiesForUser(productId, customerId));
    }
}

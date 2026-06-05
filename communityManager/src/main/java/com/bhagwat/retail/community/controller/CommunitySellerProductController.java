package com.bhagwat.retail.community.controller;

import com.bhagwat.retail.community.entity.CommunityProductMapping;
import com.bhagwat.retail.community.entity.CommunitySellerMapping;
import com.bhagwat.retail.community.service.CommunitySellerProductService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Automated community-seller-product management.
 * No manual approval — products and sellers qualify based on signals:
 *   40% keyword match + 30% subscriptions + 30% ratings
 */
@RestController
@RequestMapping("/api/community-seller-products")
@RequiredArgsConstructor
public class CommunitySellerProductController {

    private final CommunitySellerProductService service;

    // ── Signal Endpoints (called by other services via Kafka or REST) ────

    /** Signal: product keywords match community keywords */
    @PostMapping("/signal/keyword-match")
    public ResponseEntity<CommunityProductMapping> keywordSignal(@RequestBody KeywordSignal req) {
        return ResponseEntity.ok(service.onKeywordMatch(
                req.communityId, req.productId, req.sellerId, req.sellerName,
                req.matchCount, req.totalProductKeywords, req.matchingKeywords));
    }

    /** Signal: subscription created/cancelled */
    @PostMapping("/signal/subscription")
    public ResponseEntity<CommunityProductMapping> subscriptionSignal(@RequestBody SubscriptionSignal req) {
        return ResponseEntity.ok(service.onSubscriptionChange(
                req.communityId, req.productId, req.sellerId, req.sellerName,
                req.activeCount, req.totalQuantity));
    }

    /** Signal: product rated/reviewed */
    @PostMapping("/signal/rating")
    public ResponseEntity<CommunityProductMapping> ratingSignal(@RequestBody RatingSignal req) {
        return ResponseEntity.ok(service.onRatingChange(
                req.communityId, req.productId, req.sellerId, req.sellerName,
                req.avgRating, req.positiveCount, req.totalCount));
    }

    // ── Query Endpoints ─────────────────────────────────────────────────

    /**
     * Get ALL community products — every product with 1+ keyword match.
     * Ranked by weighted score. This is what the customer dashboard should call.
     */
    @GetMapping("/products/{communityId}")
    public ResponseEntity<List<CommunityProductMapping>> communityProducts(@PathVariable String communityId) {
        return ResponseEntity.ok(service.getCommunityProducts(communityId));
    }

    /**
     * Get promoted/featured products only (score >= 25).
     * For the "Top Products" or "Featured" section in the UI.
     */
    @GetMapping("/products/{communityId}/promoted")
    public ResponseEntity<List<CommunityProductMapping>> promotedProducts(@PathVariable String communityId) {
        return ResponseEntity.ok(service.getPromotedProducts(communityId));
    }

    /** Get qualified sellers for a community */
    @GetMapping("/sellers/{communityId}")
    public ResponseEntity<List<CommunitySellerMapping>> qualifiedSellers(@PathVariable String communityId) {
        return ResponseEntity.ok(service.getQualifiedSellers(communityId));
    }

    /** Get communities where a seller has qualified products */
    @GetMapping("/sellers/by-seller/{sellerId}")
    public ResponseEntity<List<CommunitySellerMapping>> sellerCommunities(@PathVariable String sellerId) {
        return ResponseEntity.ok(service.getSellerCommunities(sellerId));
    }

    /**
     * Batch: get all product mappings for multiple communities in one call.
     * Returns products grouped by communityId, each enriched with community details and weights.
     * Called by catalogService for personalized catalog (avoids N+1 REST calls).
     *
     * GET /api/community-seller-products/products-for-communities?communityIds=1,2,3
     */
    @GetMapping("/products-for-communities")
    public ResponseEntity<Map<String, Object>> productsForCommunities(
            @RequestParam List<String> communityIds) {
        return ResponseEntity.ok(service.getProductsForCommunities(communityIds));
    }

    /** Manually trigger recomputation (normally runs at 2 AM) */
    @PostMapping("/recompute")
    public ResponseEntity<Map<String, String>> recompute() {
        service.recomputeAllScores();
        return ResponseEntity.ok(Map.of("status", "recomputed"));
    }

    // ── Signal DTOs ─────────────────────────────────────────────────────

    @Data public static class KeywordSignal {
        String communityId, productId, sellerId, sellerName, matchingKeywords;
        int matchCount, totalProductKeywords;
    }

    @Data public static class SubscriptionSignal {
        String communityId, productId, sellerId, sellerName;
        int activeCount, totalQuantity;
    }

    @Data public static class RatingSignal {
        String communityId, productId, sellerId, sellerName;
        double avgRating;
        int positiveCount, totalCount;
    }
}

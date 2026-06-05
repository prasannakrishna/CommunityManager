package com.bhagwat.retail.community.service;

import com.bhagwat.retail.community.entity.*;
import com.bhagwat.retail.community.entity.CommunitySellerMapping.SellerStatus;
import com.bhagwat.retail.community.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Fully automated community-seller-product mapping.
 * No manual approval needed.
 *
 * Product qualifies for a community when:
 *   score = (0.40 × keywordMatch%) + (0.30 × subscriptionScore) + (0.30 × ratingScore)
 *   score >= 25 → QUALIFIED
 *
 * Seller qualifies for a community when:
 *   qualifiedProductCount >= 1
 *
 * OPTIMIZATION: Keyword-only matches are NOT pre-materialized.
 *   Rows in community_product_mappings are only created when there's an actual
 *   engagement signal (subscription or rating). Keyword overlap is computed on-the-fly
 *   by catalogService at query time. This keeps the table small:
 *     rows = engaged products × communities (not ALL products × ALL communities)
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CommunitySellerProductService {

    private final CommunitySellerMappingRepository sellerMappingRepo;
    private final CommunityProductMappingRepository productMappingRepo;
    private final CommunityRepository communityRepo;

    private static final double QUALIFICATION_THRESHOLD = 25.0;

    // ── Signal Handlers (called by Kafka consumers or service calls) ────

    /**
     * Signal 1: Product keywords match community keywords.
     *
     * OPTIMIZATION: Does NOT create new rows. Only enriches keyword data
     * on existing rows (those that already have subscription/rating signals).
     * Keyword-only matches are computed on-the-fly at query time by catalogService.
     */
    @Transactional
    public CommunityProductMapping onKeywordMatch(String communityId, String productId,
                                                    String sellerId, String sellerName,
                                                    int matchCount, int totalProductKeywords,
                                                    String matchingKeywords) {
        CommunityProductId cpId = new CommunityProductId(communityId, productId);
        Optional<CommunityProductMapping> existing = productMappingRepo.findById(cpId);

        if (existing.isEmpty()) {
            // No engagement signal yet — don't create a row just for keyword match.
            // catalogService computes keyword overlap on-the-fly.
            log.debug("Keyword signal: community={} product={} match={}/{} — no engagement row, skipping materialization",
                    communityId, productId, matchCount, totalProductKeywords);
            return null;
        }

        // Enrich existing engagement row with keyword data
        CommunityProductMapping mapping = existing.get();
        mapping.setKeywordOverlapCount(matchCount);
        mapping.setTotalProductKeywords(totalProductKeywords);
        mapping.recomputeScore();
        productMappingRepo.save(mapping);

        updateSellerMapping(communityId, sellerId, sellerName);

        log.info("Keyword signal (enriched): community={} product={} match={}/{} score={}",
                communityId, productId, matchCount, totalProductKeywords, mapping.getCurrentWeight());

        return mapping;
    }

    /**
     * Signal 2: Subscription created/cancelled in a community.
     * Called when a customer subscribes or unsubscribes.
     * Creates row if not exists — subscription is a real engagement signal.
     */
    @Transactional
    public CommunityProductMapping onSubscriptionChange(String communityId, String productId,
                                                          String sellerId, String sellerName,
                                                          int activeCount, int totalQuantity) {
        CommunityProductId cpId = new CommunityProductId(communityId, productId);
        CommunityProductMapping mapping = productMappingRepo.findById(cpId)
                .orElse(new CommunityProductMapping(cpId, 0.0));

        mapping.setActiveSubscriptionCount(activeCount);
        mapping.setTotalSubscribedQuantity(totalQuantity);
        mapping.recomputeScore();
        productMappingRepo.save(mapping);

        updateSellerMapping(communityId, sellerId, sellerName);

        log.info("Subscription signal: community={} product={} subs={} score={} qualified={}",
                communityId, productId, activeCount, mapping.getCurrentWeight(), mapping.isQualified());

        return mapping;
    }

    /**
     * Signal 3: Product rated/reviewed by a community member.
     * Called when a customer posts a review or rating.
     * Creates row if not exists — rating is a real engagement signal.
     */
    @Transactional
    public CommunityProductMapping onRatingChange(String communityId, String productId,
                                                    String sellerId, String sellerName,
                                                    double avgRating, int positiveCount, int totalCount) {
        CommunityProductId cpId = new CommunityProductId(communityId, productId);
        CommunityProductMapping mapping = productMappingRepo.findById(cpId)
                .orElse(new CommunityProductMapping(cpId, 0.0));

        mapping.setAvgRating(avgRating);
        mapping.setPositiveFeedbackCount(positiveCount);
        mapping.setTotalFeedbackCount(totalCount);
        mapping.recomputeScore();
        productMappingRepo.save(mapping);

        updateSellerMapping(communityId, sellerId, sellerName);

        log.info("Rating signal: community={} product={} avg={} score={} qualified={}",
                communityId, productId, avgRating, mapping.getCurrentWeight(), mapping.isQualified());

        return mapping;
    }

    // ── Queries ──────────────────────────────────────────────────────────

    /**
     * Get ALL community products — every product with 1+ keyword match.
     * Ranked by score (most keywords + subscriptions + ratings first).
     * This is what the customer dashboard shows.
     */
    @Transactional(readOnly = true)
    public List<CommunityProductMapping> getCommunityProducts(String communityId) {
        return productMappingRepo.findByCommunityIdRanked(communityId).stream()
                .filter(CommunityProductMapping::isMapped)
                .collect(Collectors.toList());
    }

    /**
     * Get promoted/featured products — score >= 25.
     * These get premium placement in the dashboard (top section).
     */
    @Transactional(readOnly = true)
    public List<CommunityProductMapping> getPromotedProducts(String communityId) {
        return productMappingRepo.findByCommunityIdRanked(communityId).stream()
                .filter(CommunityProductMapping::isQualified)
                .collect(Collectors.toList());
    }

    /** Get qualified sellers for a community */
    @Transactional(readOnly = true)
    public List<CommunitySellerMapping> getQualifiedSellers(String communityId) {
        List<CommunitySellerMapping> all = sellerMappingRepo.findByCommunityIdAndStatus(communityId, SellerStatus.ACTIVE);
        if (all.isEmpty()) {
            all = sellerMappingRepo.findByCommunityIdAndStatus(communityId, SellerStatus.APPROVED);
        }
        return all;
    }

    /** Get communities where a seller has qualified products */
    @Transactional(readOnly = true)
    public List<CommunitySellerMapping> getSellerCommunities(String sellerId) {
        return sellerMappingRepo.findBySellerId(sellerId);
    }

    /**
     * Batch: community details (keywords, name, type, category) + engagement signals.
     * Single DB query for signals + batch community lookup.
     *
     * Keyword matching is NOT done here — catalogService computes it on-the-fly
     * using product searchKeywords vs community keywords.
     *
     * Response:
     * {
     *   "communities": {
     *     "1": {
     *       communityId, communityName, communityType, interestCategory,
     *       keywords: ["organic", "food", ...],
     *       signals: [
     *         { productId, activeSubscriptionCount, avgRating, subscriptionContribution, ratingContribution }
     *       ]
     *     }
     *   }
     * }
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getProductsForCommunities(List<String> communityIds) {
        // Single batch query — only rows with engagement signals
        List<CommunityProductMapping> signals = productMappingRepo.findByCommunityIdsWithSignals(communityIds);

        // Pre-load communities in batch
        Map<String, Community> communityCache = new HashMap<>();
        for (String cId : communityIds) {
            communityCache.computeIfAbsent(cId, id -> {
                try {
                    return communityRepo.findById(Long.parseLong(id)).orElse(null);
                } catch (NumberFormatException e) {
                    return communityRepo.findByCommunityUid(id).orElse(null);
                }
            });
        }

        // Group signals by communityId
        Map<String, List<Map<String, Object>>> signalsByCommunity = new LinkedHashMap<>();
        for (CommunityProductMapping m : signals) {
            String cId = m.getId().getCommunityId();
            signalsByCommunity.computeIfAbsent(cId, k -> new ArrayList<>()).add(toSignalMap(m));
        }

        // Build response — every requested community is included (even without signals)
        Map<String, Object> communities = new LinkedHashMap<>();
        for (String cId : communityIds) {
            Community community = communityCache.get(cId);

            Map<String, Object> communityData = new LinkedHashMap<>();
            communityData.put("communityId", cId);
            communityData.put("communityName", community != null ? community.getCommunityName() : null);
            communityData.put("communityType", community != null && community.getCommunityType() != null ? community.getCommunityType().name() : null);
            communityData.put("interestCategory", community != null && community.getInterestCategory() != null ? community.getInterestCategory().name() : null);
            communityData.put("keywords", community != null && community.getKeywords() != null ? community.getKeywords() : Set.of());
            communityData.put("signals", signalsByCommunity.getOrDefault(cId, List.of()));
            communities.put(cId, communityData);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("communities", communities);
        result.put("totalSignals", signals.size());
        return result;
    }

    private Map<String, Object> toSignalMap(CommunityProductMapping m) {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("productId", m.getId().getProductId());
        s.put("activeSubscriptionCount", m.getActiveSubscriptionCount());
        s.put("totalSubscribedQuantity", m.getTotalSubscribedQuantity());
        s.put("avgRating", m.getAvgRating());
        s.put("positiveFeedbackCount", m.getPositiveFeedbackCount());
        s.put("totalFeedbackCount", m.getTotalFeedbackCount());
        return s;
    }

    // ── Auto-recompute (scheduled) ──────────────────────────────────────

    /** Recompute all scores daily at 2 AM — catches any missed signals */
    @Scheduled(cron = "0 0 2 * * *")
    @Transactional
    public void recomputeAllScores() {
        log.info("Recomputing all community-product scores...");
        List<CommunityProductMapping> all = productMappingRepo.findAll();
        int qualified = 0;
        for (CommunityProductMapping m : all) {
            m.recomputeScore();
            if (m.isQualified()) qualified++;
        }
        productMappingRepo.saveAll(all);
        log.info("Recomputed {} mappings, {} qualified", all.size(), qualified);
    }

    // ── Internal ────────────────────────────────────────────────────────

    /**
     * Auto-update seller mapping based on their product scores.
     * Seller becomes ACTIVE when they have at least 1 qualified product.
     */
    private void updateSellerMapping(String communityId, String sellerId, String sellerName) {
        CommunitySellerMapping sellerMapping = sellerMappingRepo.findByCommunityIdAndSellerId(communityId, sellerId)
                .orElseGet(() -> {
                    CommunitySellerMapping m = CommunitySellerMapping.builder()
                            .communityId(communityId)
                            .sellerId(sellerId)
                            .sellerName(sellerName)
                            .status(SellerStatus.APPLIED)
                            .appliedAt(Instant.now())
                            .build();
                    return sellerMappingRepo.save(m);
                });

        // Count qualified products for this seller in this community
        long qualifiedCount = productMappingRepo.findByCommunityIdRanked(communityId).stream()
                .filter(CommunityProductMapping::isQualified)
                .count();

        sellerMapping.setApprovedProductCount((int) qualifiedCount);

        if (qualifiedCount >= 1 && sellerMapping.getStatus() != SellerStatus.ACTIVE) {
            sellerMapping.setStatus(SellerStatus.ACTIVE);
            sellerMapping.setApprovedAt(Instant.now());
            log.info("Seller {} auto-activated in community {} with {} qualified products",
                    sellerId, communityId, qualifiedCount);
        }

        sellerMappingRepo.save(sellerMapping);
    }
}

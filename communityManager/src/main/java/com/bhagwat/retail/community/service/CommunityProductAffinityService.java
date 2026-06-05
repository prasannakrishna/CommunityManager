package com.bhagwat.retail.community.service;

import com.bhagwat.retail.community.entity.*;
import com.bhagwat.retail.community.repository.CommunityMemberSearchRepository;
import com.bhagwat.retail.community.repository.CommunityProductMappingRepository;
import com.bhagwat.retail.community.repository.CommunityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CommunityProductAffinityService {

    private final CommunityProductMappingRepository mappingRepository;
    private final CommunityMemberSearchRepository memberSearchRepository;
    private final CommunityRepository communityRepository;

    /**
     * Get communities matching a product for a specific user.
     * Returns only communities the user is part of, ranked by affinity score.
     *
     * This is THE API the frontend calls when a user subscribes to a product
     * that matches multiple communities.
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getMatchingCommunitiesForUser(String productId, String customerId) {
        // 1. Get all communities the user belongs to
        List<CommunityMemberDocument> memberships = memberSearchRepository.findByCustomerId(customerId);
        Set<String> userCommunityIds = memberships.stream()
                .map(CommunityMemberDocument::getCommunityId)
                .collect(Collectors.toSet());

        if (userCommunityIds.isEmpty()) {
            log.info("User {} has no communities", customerId);
            return Collections.emptyList();
        }

        // 2. Get all community-product mappings for this product, ranked by score
        List<CommunityProductMapping> allMappings = mappingRepository.findByProductIdRanked(productId);

        // 3. Filter to only user's communities
        List<CommunityProductMapping> userMappings = allMappings.stream()
                .filter(m -> userCommunityIds.contains(m.getId().getCommunityId()))
                .collect(Collectors.toList());

        // 4. If no mappings exist yet, fall back to keyword matching
        if (userMappings.isEmpty()) {
            log.info("No affinity mappings for product {}, falling back to keyword match", productId);
            return fallbackKeywordMatch(productId, userCommunityIds);
        }

        // 5. Build response with community details
        return userMappings.stream().map(m -> {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("communityId", m.getId().getCommunityId());
            entry.put("productId", productId);
            entry.put("affinityScore", m.getCurrentWeight());
            entry.put("activeSubscriptions", m.getActiveSubscriptionCount());
            entry.put("avgRating", m.getAvgRating());
            entry.put("positiveFeedback", m.getPositiveFeedbackCount());
            entry.put("keywordOverlap", m.getKeywordOverlapCount());

            // Add community name and keywords
            communityRepository.findById(Long.parseLong(m.getId().getCommunityId()))
                    .ifPresent(c -> {
                        entry.put("communityName", c.getCommunityName());
                        entry.put("keywords", c.getKeywords());
                    });

            return entry;
        }).collect(Collectors.toList());
    }

    /**
     * Fallback: match by keyword overlap when no affinity mappings exist yet.
     * Creates initial mappings based on keyword overlap.
     */
    private List<Map<String, Object>> fallbackKeywordMatch(String productId, Set<String> userCommunityIds) {
        List<Map<String, Object>> results = new ArrayList<>();

        for (String communityId : userCommunityIds) {
            try {
                Community community = communityRepository.findById(Long.parseLong(communityId)).orElse(null);
                if (community == null || community.getKeywords() == null) continue;

                // For now, include all user communities — keyword matching against product
                // requires product keywords which we don't have here. The affinity service
                // should be populated by a Kafka event when products are created.
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("communityId", communityId);
                entry.put("productId", productId);
                entry.put("affinityScore", 0.0);
                entry.put("communityName", community.getCommunityName());
                entry.put("keywords", community.getKeywords());
                entry.put("source", "KEYWORD_FALLBACK");
                results.add(entry);
            } catch (Exception e) {
                log.warn("Failed to process community {}: {}", communityId, e.getMessage());
            }
        }

        return results;
    }

    /**
     * Update affinity mapping when a subscription is created/cancelled.
     * Called via Kafka event from cartService.
     */
    @Transactional
    public void updateSubscriptionSignal(String communityId, String productId,
                                          int activeCount, int totalQuantity) {
        CommunityProductId id = new CommunityProductId(communityId, productId);
        CommunityProductMapping mapping = mappingRepository.findById(id)
                .orElseGet(() -> {
                    CommunityProductMapping m = new CommunityProductMapping(id, 0.0);
                    return m;
                });

        mapping.setActiveSubscriptionCount(activeCount);
        mapping.setTotalSubscribedQuantity(totalQuantity);
        mapping.recomputeScore();
        mappingRepository.save(mapping);

        log.info("Updated subscription signal: community={} product={} subs={} score={}",
                communityId, productId, activeCount, mapping.getCurrentWeight());
    }

    /**
     * Update affinity mapping when a product gets a new rating/review.
     */
    @Transactional
    public void updateFeedbackSignal(String communityId, String productId,
                                      double avgRating, int positiveCount, int totalCount) {
        CommunityProductId id = new CommunityProductId(communityId, productId);
        CommunityProductMapping mapping = mappingRepository.findById(id)
                .orElseGet(() -> new CommunityProductMapping(id, 0.0));

        mapping.setAvgRating(avgRating);
        mapping.setPositiveFeedbackCount(positiveCount);
        mapping.setTotalFeedbackCount(totalCount);
        mapping.recomputeScore();
        mappingRepository.save(mapping);

        log.info("Updated feedback signal: community={} product={} avgRating={} score={}",
                communityId, productId, avgRating, mapping.getCurrentWeight());
    }
}

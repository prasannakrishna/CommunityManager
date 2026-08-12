package com.bhagwat.retail.community.service;

import com.bhagwat.retail.community.entity.Community;
import com.bhagwat.retail.community.entity.ProductCommunityAffinityDocument;
import com.bhagwat.retail.community.entity.ProductCommunityAffinityDocument.AffinityTier;
import com.bhagwat.retail.community.entity.ProductCommunityAffinityDocument.CommunityMatch;
import com.bhagwat.retail.community.repository.CommunityRepository;
import com.bhagwat.retail.community.repository.ProductCommunityAffinityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Core engine that computes keyword affinity between a product and all communities.
 *
 * Algorithm:
 *   1. Load all communities with their keywords
 *   2. For each community, compute keyword intersection with the product's keywords
 *   3. Group communities into tiers by match count (descending)
 *   4. For each community in a tier, record which product keywords are missing
 *   5. Persist the result as a MongoDB document for fast retrieval
 *
 * Design decisions:
 *   - Only communities with at least 1 keyword match are included
 *   - Tiers are ordered from highest match to lowest
 *   - Empty tiers (no communities at that match level) are excluded
 *   - The computation is idempotent — calling it again for the same product replaces the document
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ProductCommunityAffinityEngine {

    private final CommunityRepository communityRepository;
    private final ProductCommunityAffinityRepository affinityRepository;

    /**
     * Compute and persist the affinity document for a product.
     *
     * @param productId   the product identifier
     * @param sellerId    the seller/tenant identifier
     * @param productName human-readable product name
     * @param productKeywords the product's keywords (hashKeys from sellerService)
     * @return the persisted affinity document
     */
    public ProductCommunityAffinityDocument computeAndStore(
            String productId, String sellerId, String productName, Set<String> productKeywords) {

        if (productKeywords == null || productKeywords.isEmpty()) {
            log.warn("Cannot compute affinity for product {} — no keywords provided", productId);
            return null;
        }

        log.info("Computing product-community affinity: productId={} keywords={}", productId, productKeywords.size());

        // Normalize product keywords to lowercase for case-insensitive matching
        Set<String> normalizedProductKeywords = productKeywords.stream()
                .map(String::toLowerCase)
                .map(String::trim)
                .filter(k -> !k.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));

        // Load all communities with keywords
        List<Community> allCommunities = communityRepository.findAll();

        // Compute matches per community
        Map<Integer, List<CommunityMatch>> tierMap = new TreeMap<>(Comparator.reverseOrder());

        for (Community community : allCommunities) {
            if (community.getKeywords() == null || community.getKeywords().isEmpty()) continue;

            Set<String> communityKeywords = community.getKeywords().stream()
                    .map(String::toLowerCase)
                    .map(String::trim)
                    .collect(Collectors.toSet());

            // Compute intersection (matched keywords)
            Set<String> matched = new LinkedHashSet<>(normalizedProductKeywords);
            matched.retainAll(communityKeywords);

            if (matched.isEmpty()) continue; // No overlap — skip

            // Compute missing (product keywords NOT in this community)
            Set<String> missing = new LinkedHashSet<>(normalizedProductKeywords);
            missing.removeAll(communityKeywords);

            int matchCount = matched.size();

            CommunityMatch communityMatch = CommunityMatch.builder()
                    .communityId(String.valueOf(community.getId()))
                    .communityName(community.getCommunityName())
                    .matchedKeywords(matched)
                    .missingKeywords(missing)
                    .build();

            tierMap.computeIfAbsent(matchCount, k -> new ArrayList<>()).add(communityMatch);
        }

        // Build tier list (only non-empty tiers, sorted by matchCount descending)
        List<AffinityTier> affinityTiers = tierMap.entrySet().stream()
                .map(entry -> AffinityTier.builder()
                        .matchCount(entry.getKey())
                        .missingCount(normalizedProductKeywords.size() - entry.getKey())
                        .communities(entry.getValue())
                        .build())
                .collect(Collectors.toList());

        int totalMatched = tierMap.values().stream().mapToInt(List::size).sum();

        // Upsert the document
        ProductCommunityAffinityDocument document = affinityRepository
                .findByProductIdAndSellerId(productId, sellerId)
                .orElse(ProductCommunityAffinityDocument.builder()
                        .productId(productId)
                        .sellerId(sellerId)
                        .computedAt(Instant.now())
                        .build());

        document.setProductName(productName);
        document.setProductKeywords(normalizedProductKeywords);
        document.setAffinityTiers(affinityTiers);
        document.setTotalMatchedCommunities(totalMatched);
        document.setUpdatedAt(Instant.now());

        ProductCommunityAffinityDocument saved = affinityRepository.save(document);

        log.info("Product-community affinity computed: productId={} totalCommunities={} tiers={}",
                productId, totalMatched, affinityTiers.size());

        return saved;
    }

    /**
     * Retrieve the pre-computed affinity for a product.
     */
    public Optional<ProductCommunityAffinityDocument> getAffinity(String productId) {
        return affinityRepository.findByProductId(productId);
    }

    /**
     * Retrieve all affinities for a seller's products.
     */
    public List<ProductCommunityAffinityDocument> getAffinitiesBySeller(String sellerId) {
        return affinityRepository.findBySellerId(sellerId);
    }

    /**
     * Reverse affinity: when a community is created or updated, find all products
     * that match its keywords and update their affinity documents + mappings.
     *
     * @param communityId   the new/updated community ID
     * @param communityName community display name
     * @param communityKeywords the community's keywords
     */
    public void recomputeForCommunity(String communityId, String communityName, Set<String> communityKeywords) {
        if (communityKeywords == null || communityKeywords.isEmpty()) {
            log.warn("Cannot compute reverse affinity for community {} — no keywords", communityId);
            return;
        }

        Set<String> normalizedCommunityKw = communityKeywords.stream()
                .map(String::toLowerCase)
                .map(String::trim)
                .filter(k -> !k.isEmpty())
                .collect(Collectors.toSet());

        log.info("Recomputing reverse affinity for community={} keywords={}", communityId, normalizedCommunityKw.size());

        // Find all existing affinity documents (all products) and update them
        List<ProductCommunityAffinityDocument> allAffinities = affinityRepository.findAll();

        int updated = 0;
        for (ProductCommunityAffinityDocument affinity : allAffinities) {
            if (affinity.getProductKeywords() == null || affinity.getProductKeywords().isEmpty()) continue;

            // Compute overlap between this product's keywords and the new community
            Set<String> productKw = affinity.getProductKeywords().stream()
                    .map(String::toLowerCase)
                    .collect(Collectors.toSet());

            Set<String> matched = new LinkedHashSet<>(productKw);
            matched.retainAll(normalizedCommunityKw);

            if (matched.isEmpty()) continue; // No overlap with this product

            Set<String> missing = new LinkedHashSet<>(productKw);
            missing.removeAll(normalizedCommunityKw);

            int matchCount = matched.size();

            // Check if community already exists in the tiers
            boolean found = false;
            if (affinity.getAffinityTiers() != null) {
                for (AffinityTier tier : affinity.getAffinityTiers()) {
                    tier.getCommunities().removeIf(c -> communityId.equals(c.getCommunityId()));
                }
                // Remove empty tiers
                affinity.getAffinityTiers().removeIf(t -> t.getCommunities().isEmpty());
            }

            // Add to the correct tier
            CommunityMatch newMatch = CommunityMatch.builder()
                    .communityId(communityId)
                    .communityName(communityName)
                    .matchedKeywords(matched)
                    .missingKeywords(missing)
                    .build();

            if (affinity.getAffinityTiers() == null) {
                affinity.setAffinityTiers(new ArrayList<>());
            }

            // Find or create the tier for this matchCount
            AffinityTier targetTier = affinity.getAffinityTiers().stream()
                    .filter(t -> t.getMatchCount() == matchCount)
                    .findFirst()
                    .orElse(null);

            if (targetTier == null) {
                targetTier = AffinityTier.builder()
                        .matchCount(matchCount)
                        .missingCount(productKw.size() - matchCount)
                        .communities(new ArrayList<>())
                        .build();
                affinity.getAffinityTiers().add(targetTier);
                // Re-sort tiers by matchCount descending
                affinity.getAffinityTiers().sort((a, b) -> Integer.compare(b.getMatchCount(), a.getMatchCount()));
            }

            targetTier.getCommunities().add(newMatch);

            // Recount total
            int total = affinity.getAffinityTiers().stream()
                    .mapToInt(t -> t.getCommunities().size())
                    .sum();
            affinity.setTotalMatchedCommunities(total);
            affinity.setUpdatedAt(Instant.now());

            affinityRepository.save(affinity);
            updated++;
        }

        log.info("Reverse affinity complete for community={}: updated {} product affinity documents", communityId, updated);
    }
}

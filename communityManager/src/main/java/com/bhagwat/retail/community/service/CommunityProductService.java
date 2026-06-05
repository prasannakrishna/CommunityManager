package com.bhagwat.retail.community.service;

import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import com.bhagwat.retail.community.entity.CommunityMemberDocument;
import com.bhagwat.retail.community.entity.CommunityProductCatalogDocument;
import com.bhagwat.retail.community.repository.CommunityMemberSearchRepository;
import com.bhagwat.retail.community.repository.CommunityProductCatalogSearchRepository;
import com.bhagwat.retail.community.repository.CommunityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommunityProductService {

    private final CommunityMemberSearchRepository communityMemberSearchRepository;
    private final CommunityProductCatalogSearchRepository communityProductCatalogSearchRepository;
    private final CommunityRepository communityRepository;
    private final ElasticsearchOperations elasticsearchOperations;

    // ── Simple catalog queries ─────────────────────────────────────────────────

    public List<CommunityProductCatalogDocument> getProductsForCustomer(String customerId) {
        List<CommunityMemberDocument> memberships =
                communityMemberSearchRepository.findByCustomerId(customerId);
        if (memberships.isEmpty()) return Collections.emptyList();
        return (List<CommunityProductCatalogDocument>) communityProductCatalogSearchRepository.findAll();
    }

    public List<CommunityProductCatalogDocument> getProductsByKeywords(Set<String> keywords) {
        return communityProductCatalogSearchRepository.findByKeywordsIn(List.copyOf(keywords));
    }

    public List<CommunityProductCatalogDocument> getProductsBySeller(String sellerId) {
        return communityProductCatalogSearchRepository.findBySellerId(sellerId);
    }

    public List<CommunityProductCatalogDocument> searchProducts(String query) {
        return communityProductCatalogSearchRepository.searchByText(query);
    }

    // ── Product feed (relevance or newest) ────────────────────────────────────

    /**
     * Returns products for a user's community feed, ordered by:
     *
     *   RELEVANCE (default) — products matching the most community keywords appear first.
     *     Powered by Elasticsearch bool/should scoring: each keyword match adds +1 to
     *     the document score. A product matching 5 of a user's 7 community keywords
     *     ranks above one matching only 1.
     *
     *   NEWEST — same keyword filter, but ordered by createdAt descending so the
     *     most recently added catalog entries surface first.
     *
     * Pipeline:
     *   1. community_members ES   → user's communityIds
     *   2. community PostgreSQL   → collect all keywords across those communities
     *   3. community_products ES  → bool/should query with all collected keywords
     *   4. Sort by _score (RELEVANCE) or createdAt (NEWEST)
     *
     * @param userId UUID string of the customer
     * @param sort   "RELEVANCE" or "NEWEST"
     */
    public List<CommunityProductCatalogDocument> getProductFeed(String userId, String sort) {

        // Step 1 — get the user's community IDs from Elasticsearch
        List<CommunityMemberDocument> memberships =
                communityMemberSearchRepository.findByCustomerId(userId);
        if (memberships.isEmpty()) return Collections.emptyList();

        // Step 2 — gather all keywords from those communities (PostgreSQL)
        Set<String> allKeywords = new LinkedHashSet<>();
        for (CommunityMemberDocument membership : memberships) {
            try {
                Long communityId = Long.parseLong(membership.getCommunityId());
                communityRepository.findById(communityId)
                        .ifPresent(community -> {
                            if (community.getKeywords() != null) {
                                allKeywords.addAll(community.getKeywords());
                            }
                        });
            } catch (NumberFormatException ignored) {
                // communityId not a Long — skip
            }
        }
        if (allKeywords.isEmpty()) return Collections.emptyList();

        // Step 3 — build a bool/should query where each keyword is one should clause.
        // Elasticsearch _score = number of matching should clauses, so products
        // matching more community keywords naturally rank higher.
        List<Query> shouldClauses = allKeywords.stream()
                .map(kw -> Query.of(q -> q.term(t -> t.field("keywords.keyword").value(kw))))
                .collect(Collectors.toList());

        BoolQuery boolQuery = BoolQuery.of(b -> b
                .should(shouldClauses)
                .minimumShouldMatch("1"));   // at least 1 keyword must match

        // Step 4 — execute with appropriate sort
        NativeQuery nativeQuery;
        if ("NEWEST".equalsIgnoreCase(sort)) {
            nativeQuery = NativeQuery.builder()
                    .withQuery(Query.of(q -> q.bool(boolQuery)))
                    .withSort(Sort.by(Sort.Direction.DESC, "createdAt"))
                    .build();
        } else {
            // RELEVANCE: no explicit sort → ES defaults to _score desc
            nativeQuery = NativeQuery.builder()
                    .withQuery(Query.of(q -> q.bool(boolQuery)))
                    .build();
        }

        SearchHits<CommunityProductCatalogDocument> hits =
                elasticsearchOperations.search(nativeQuery, CommunityProductCatalogDocument.class);

        return hits.stream()
                .map(SearchHit::getContent)
                .collect(Collectors.toList());
    }
}

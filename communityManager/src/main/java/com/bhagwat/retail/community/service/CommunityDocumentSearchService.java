package com.bhagwat.retail.community.service;

import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.QueryBuilders;
import com.bhagwat.retail.community.entity.CommunityDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CommunityDocumentSearchService {

    private final ElasticsearchOperations elasticsearchOperations;

    @Autowired
    public CommunityDocumentSearchService(ElasticsearchOperations elasticsearchOperations) {
        this.elasticsearchOperations = elasticsearchOperations;
    }

    public List<CommunityDocument> fuzzySearchPrioritizedAndFiltered(
            List<String> searchKeys,
            String communityType,
            String interestCategory) {

        if (searchKeys == null || searchKeys.isEmpty()) {
            return List.of();
        }

        BoolQuery.Builder mainBoolQueryBuilder = QueryBuilders.bool();

        for (String key : searchKeys) {
            mainBoolQueryBuilder.should(s -> s
                    .multiMatch(mm -> mm
                            .fields("keywords", "communityName")
                            .query(key)
                            .fuzziness("AUTO")
                    )
            );
        }

        if (communityType != null && !communityType.isBlank()) {
            mainBoolQueryBuilder.filter(f -> f
                    .term(t -> t.field("type").value(communityType))
            );
        }

        if (interestCategory != null && !interestCategory.isBlank()) {
            mainBoolQueryBuilder.filter(f -> f
                    .term(t -> t.field("interestCategory").value(interestCategory))
            );
        }

        Query query = NativeQuery.builder()
                .withQuery(q -> q.bool(mainBoolQueryBuilder.build()))
                .withMaxResults(100)
                .build();

        SearchHits<CommunityDocument> hits = elasticsearchOperations.search(query, CommunityDocument.class);

        return hits.stream().map(hit -> {
            CommunityDocument doc = hit.getContent();
            doc.setScore(hit.getScore());
            return doc;
        }).collect(Collectors.toList());
    }
}

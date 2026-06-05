package com.bhagwat.retail.community.repository;

import com.bhagwat.retail.community.entity.CommunityProductCatalogDocument;
import org.springframework.data.elasticsearch.annotations.Query;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CommunityProductCatalogSearchRepository extends ElasticsearchRepository<CommunityProductCatalogDocument, String> {

    Optional<CommunityProductCatalogDocument> findByProductId(String productId);

    List<CommunityProductCatalogDocument> findBySellerId(String sellerId);

    @Query("""
            {
              "terms": {
                "keywords.keyword": ?0
              }
            }
            """)
    List<CommunityProductCatalogDocument> findByKeywordsIn(List<String> keywords);

    @Query("""
            {
              "multi_match": {
                "query": "?0",
                "fields": ["productName", "keywords"],
                "fuzziness": "AUTO"
              }
            }
            """)
    List<CommunityProductCatalogDocument> searchByText(String query);
}

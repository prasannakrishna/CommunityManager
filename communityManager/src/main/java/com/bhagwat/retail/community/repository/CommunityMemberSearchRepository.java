package com.bhagwat.retail.community.repository;

import com.bhagwat.retail.community.entity.CommunityMemberDocument;
import org.springframework.data.elasticsearch.annotations.Query;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CommunityMemberSearchRepository extends ElasticsearchRepository<CommunityMemberDocument, String> {

    List<CommunityMemberDocument> findByCommunityId(String communityId);

    List<CommunityMemberDocument> findByCustomerId(String customerId);

    Optional<CommunityMemberDocument> findByCommunityIdAndCustomerId(String communityId, String customerId);

    List<CommunityMemberDocument> findByCommunityIdAndIsModerator(String communityId, boolean isModerator);

    void deleteByCommunityIdAndCustomerId(String communityId, String customerId);

    @Query("""
            {
              "bool": {
                "must": [
                  { "term": { "customerId": "?0" } },
                  { "term": { "isModerator": true } }
                ]
              }
            }
            """)
    List<CommunityMemberDocument> findModeratedCommunitiesByCustomerId(String customerId);
}

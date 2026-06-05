package com.bhagwat.retail.community.repository;

import com.bhagwat.retail.community.entity.CommunityProductId;
import com.bhagwat.retail.community.entity.CommunityProductMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CommunityProductMappingRepository extends JpaRepository<CommunityProductMapping, CommunityProductId> {

    /** All mappings for a product, ranked by affinity score desc */
    @Query("SELECT m FROM CommunityProductMapping m WHERE m.id.productId = :productId ORDER BY m.currentWeight DESC")
    List<CommunityProductMapping> findByProductIdRanked(@Param("productId") String productId);

    /** All mappings for a community */
    @Query("SELECT m FROM CommunityProductMapping m WHERE m.id.communityId = :communityId ORDER BY m.currentWeight DESC")
    List<CommunityProductMapping> findByCommunityIdRanked(@Param("communityId") String communityId);

    /** Batch: all mappings for multiple communities in one query, ranked by weight */
    @Query("SELECT m FROM CommunityProductMapping m WHERE m.id.communityId IN :communityIds ORDER BY m.id.communityId, m.currentWeight DESC")
    List<CommunityProductMapping> findByCommunityIdsRanked(@Param("communityIds") List<String> communityIds);

    /** Batch: only rows with real engagement signals (subscription or rating) — no keyword-only rows */
    @Query("SELECT m FROM CommunityProductMapping m WHERE m.id.communityId IN :communityIds " +
           "AND (m.activeSubscriptionCount > 0 OR m.avgRating IS NOT NULL) " +
           "ORDER BY m.id.communityId")
    List<CommunityProductMapping> findByCommunityIdsWithSignals(@Param("communityIds") List<String> communityIds);

    /** Specific mapping */
    Optional<CommunityProductMapping> findById(CommunityProductId id);
}

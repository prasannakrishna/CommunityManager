package com.bhagwat.retail.community.repository;

import com.bhagwat.retail.community.entity.CommunityMemberCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CommunityMemberCodeRepository extends JpaRepository<CommunityMemberCode, Long> {
    Optional<CommunityMemberCode> findByCommunityIdAndCustomerId(Long communityId, UUID customerId);

    @Query("select coalesce(max(c.seq), 0) from CommunityMemberCode c where c.communityId = :communityId")
    int maxSeq(Long communityId);
}

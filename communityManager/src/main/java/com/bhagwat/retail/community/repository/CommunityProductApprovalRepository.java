package com.bhagwat.retail.community.repository;

import com.bhagwat.retail.community.entity.CommunityProductApproval;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface CommunityProductApprovalRepository extends JpaRepository<CommunityProductApproval, Long> {
    Optional<CommunityProductApproval> findByCommunityIdAndProductIdAndSellerId(String communityId, String productId, String sellerId);
    List<CommunityProductApproval> findByCommunityIdAndStatus(String communityId, CommunityProductApproval.ApprovalStatus status);
    List<CommunityProductApproval> findByCommunityIdAndStatusIn(String communityId, List<CommunityProductApproval.ApprovalStatus> statuses);
    List<CommunityProductApproval> findBySellerIdAndStatus(String sellerId, CommunityProductApproval.ApprovalStatus status);
    List<CommunityProductApproval> findByCommunityIdOrderByCreatedAtDesc(String communityId);
}

package com.bhagwat.retail.community.repository;

import com.bhagwat.retail.community.entity.CommunityNeedsAttention;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommunityNeedsAttentionRepository extends JpaRepository<CommunityNeedsAttention, Long> {
    List<CommunityNeedsAttention> findByStatusOrderByCreatedAtDesc(String status);
    List<CommunityNeedsAttention> findByCommunityId(String communityId);
}

package com.bhagwat.retail.community.repository;

import com.bhagwat.retail.community.entity.CommunitySellerMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface CommunitySellerMappingRepository extends JpaRepository<CommunitySellerMapping, Long> {
    Optional<CommunitySellerMapping> findByCommunityIdAndSellerId(String communityId, String sellerId);
    List<CommunitySellerMapping> findByCommunityIdAndStatus(String communityId, CommunitySellerMapping.SellerStatus status);
    List<CommunitySellerMapping> findBySellerId(String sellerId);
}

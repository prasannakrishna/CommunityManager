package com.bhagwat.retail.community.repository;

import com.bhagwat.retail.community.entity.ProductCommunityAffinityDocument;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductCommunityAffinityRepository extends MongoRepository<ProductCommunityAffinityDocument, String> {

    Optional<ProductCommunityAffinityDocument> findByProductIdAndSellerId(String productId, String sellerId);

    Optional<ProductCommunityAffinityDocument> findByProductId(String productId);

    List<ProductCommunityAffinityDocument> findBySellerId(String sellerId);

    void deleteByProductIdAndSellerId(String productId, String sellerId);
}

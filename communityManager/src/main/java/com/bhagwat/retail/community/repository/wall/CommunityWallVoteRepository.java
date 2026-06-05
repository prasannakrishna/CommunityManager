package com.bhagwat.retail.community.repository.wall;

import com.bhagwat.retail.community.entity.CommunityWallVote;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface CommunityWallVoteRepository extends MongoRepository<CommunityWallVote, String> {

    Optional<CommunityWallVote> findByPostIdAndUserId(String postId, String userId);

    boolean existsByPostIdAndUserId(String postId, String userId);
}

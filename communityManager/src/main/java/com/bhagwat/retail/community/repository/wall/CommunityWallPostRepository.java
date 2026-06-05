package com.bhagwat.retail.community.repository.wall;

import com.bhagwat.retail.community.entity.CommunityWallPost;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;

public interface CommunityWallPostRepository extends MongoRepository<CommunityWallPost, String> {

    // Cursor-based pagination: communityId feed, newest first, before a given timestamp
    List<CommunityWallPost> findByCommunityIdAndCreatedAtBeforeOrderByCreatedAtDesc(
            String communityId, Instant before);

    List<CommunityWallPost> findByCommunityIdOrderByCreatedAtDesc(String communityId);

    List<CommunityWallPost> findByAuthorId(String authorId);
}

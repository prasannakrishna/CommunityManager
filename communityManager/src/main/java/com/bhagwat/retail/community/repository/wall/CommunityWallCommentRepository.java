package com.bhagwat.retail.community.repository.wall;

import com.bhagwat.retail.community.entity.CommunityWallComment;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface CommunityWallCommentRepository extends MongoRepository<CommunityWallComment, String> {

    List<CommunityWallComment> findByPostIdOrderByCreatedAtAsc(String postId);

    long countByPostId(String postId);
}

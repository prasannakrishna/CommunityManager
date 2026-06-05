package com.bhagwat.retail.community.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Comment on a community wall post.
 * TTL matches parent post (90 days).
 *
 * Index: (postId, createdAt ASC) — chronological comment thread per post
 */
@Data
@Document(collection = "community_wall_comments")
@CompoundIndexes({
    @CompoundIndex(name = "post_comments_idx", def = "{'postId': 1, 'createdAt': 1}")
})
public class CommunityWallComment {

    @Id
    private String id;

    private String postId;
    private String authorId;
    private String commentText;

    @Indexed(expireAfterSeconds = 7_776_000)   // 90 days
    private Instant createdAt;
}

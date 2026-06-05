package com.bhagwat.retail.community.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Tracks whether a user has upvoted or downvoted a post.
 * Unique compound index on (postId, userId) prevents duplicate votes.
 * Actual counters are stored denormalized on CommunityWallPost and updated
 * atomically via MongoTemplate $inc.
 *
 * TTL matches parent post (90 days).
 */
@Data
@Document(collection = "community_wall_votes")
@CompoundIndexes({
    @CompoundIndex(name = "post_user_vote_idx", def = "{'postId': 1, 'userId': 1}", unique = true)
})
public class CommunityWallVote {

    @Id
    private String id;

    private String postId;
    private String userId;
    private VoteType voteType;     // UPVOTE | DOWNVOTE

    @Indexed(expireAfterSeconds = 7_776_000)   // 90 days
    private Instant createdAt;

    public enum VoteType {
        UPVOTE, DOWNVOTE
    }
}

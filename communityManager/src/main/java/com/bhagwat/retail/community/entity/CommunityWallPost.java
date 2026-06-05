package com.bhagwat.retail.community.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

/**
 * A product review post on the community wall.
 * TTL: auto-expires after 90 days (Facebook-wall style).
 *
 * Indexes:
 *  - (communityId, createdAt DESC) — for paginated community feed
 *  - createdAt (TTL, 90 days)     — auto-expiry
 */
@Data
@Document(collection = "community_wall_posts")
@CompoundIndexes({
    @CompoundIndex(name = "community_feed_idx", def = "{'communityId': 1, 'createdAt': -1}")
})
public class CommunityWallPost {

    @Id
    private String id;

    private String communityId;
    private String authorId;       // customerId of the poster
    private String authorName;
    private String productId;      // product being reviewed
    private String productName;

    private String reviewText;
    private int    rating;         // 1–5 stars

    private String mediaUrl;       // URL of attached photo/video
    private String mediaType;      // "image" or "video"

    private List<String> keywords;

    private int upvotes   = 0;
    private int downvotes = 0;
    private int commentCount = 0;

    @Indexed(expireAfterSeconds = 7_776_000)   // 90 days
    private Instant createdAt;
}

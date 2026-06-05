package com.bhagwat.retail.community.service;

import com.bhagwat.retail.community.dto.AddCommentRequest;
import com.bhagwat.retail.community.dto.CreateWallPostRequest;
import com.bhagwat.retail.community.dto.VoteRequest;
import com.bhagwat.retail.community.entity.CommunityWallComment;
import com.bhagwat.retail.community.entity.CommunityWallPost;
import com.bhagwat.retail.community.entity.CommunityWallVote;
import com.bhagwat.retail.community.entity.CommunityWallVote.VoteType;
import com.bhagwat.retail.community.repository.wall.CommunityWallCommentRepository;
import com.bhagwat.retail.community.repository.wall.CommunityWallPostRepository;
import com.bhagwat.retail.community.repository.wall.CommunityWallVoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CommunityWallService {

    private final CommunityWallPostRepository    postRepository;
    private final CommunityWallCommentRepository commentRepository;
    private final CommunityWallVoteRepository    voteRepository;
    private final MongoTemplate                  mongoTemplate;

    // ── Posts ─────────────────────────────────────────────────────────────────

    public CommunityWallPost createPost(CreateWallPostRequest req) {
        CommunityWallPost post = new CommunityWallPost();
        post.setCommunityId(req.getCommunityId());
        post.setAuthorId(req.getAuthorId());
        post.setAuthorName(req.getAuthorName());
        post.setProductId(req.getProductId());
        post.setProductName(req.getProductName());
        post.setReviewText(req.getReviewText());
        post.setRating(req.getRating());
        post.setMediaUrl(req.getMediaUrl());
        post.setMediaType(req.getMediaType());
        post.setKeywords(req.getKeywords());
        post.setCreatedAt(Instant.now());
        return postRepository.save(post);
    }

    /**
     * Cursor-based feed: returns up to {@code pageSize} posts created before
     * {@code lastSeenCreatedAt} (pass null to load the first page).
     */
    public List<CommunityWallPost> getCommunityFeed(String communityId,
                                                    Instant lastSeenCreatedAt,
                                                    int pageSize) {
        List<CommunityWallPost> results;
        if (lastSeenCreatedAt == null) {
            results = postRepository.findByCommunityIdOrderByCreatedAtDesc(communityId);
        } else {
            results = postRepository
                    .findByCommunityIdAndCreatedAtBeforeOrderByCreatedAtDesc(communityId, lastSeenCreatedAt);
        }
        return results.stream().limit(pageSize).toList();
    }

    // ── Votes ─────────────────────────────────────────────────────────────────

    /**
     * Casts a vote. If the user has already voted with the same type, no-op.
     * If switching vote type (up→down or down→up), reverts the old counter
     * and applies the new one atomically.
     *
     * All counter changes use MongoDB $inc to avoid read-modify-write races.
     */
    public String vote(String postId, VoteRequest req) {
        String userId   = req.getUserId();
        VoteType newType = req.getVoteType();

        return voteRepository.findByPostIdAndUserId(postId, userId)
                .map(existing -> {
                    if (existing.getVoteType() == newType) {
                        return "Already voted " + newType;
                    }
                    // Switch vote: revert old counter, apply new counter
                    if (existing.getVoteType() == VoteType.UPVOTE) {
                        incrementCounter(postId, "upvotes",   -1);
                        incrementCounter(postId, "downvotes", +1);
                    } else {
                        incrementCounter(postId, "downvotes", -1);
                        incrementCounter(postId, "upvotes",   +1);
                    }
                    existing.setVoteType(newType);
                    voteRepository.save(existing);
                    return "Vote switched to " + newType;
                })
                .orElseGet(() -> {
                    // New vote
                    CommunityWallVote vote = new CommunityWallVote();
                    vote.setPostId(postId);
                    vote.setUserId(userId);
                    vote.setVoteType(newType);
                    vote.setCreatedAt(Instant.now());
                    voteRepository.save(vote);

                    String field = (newType == VoteType.UPVOTE) ? "upvotes" : "downvotes";
                    incrementCounter(postId, field, +1);
                    return newType + " recorded";
                });
    }

    // ── Comments ──────────────────────────────────────────────────────────────

    public CommunityWallComment addComment(String postId, AddCommentRequest req) {
        CommunityWallComment comment = new CommunityWallComment();
        comment.setPostId(postId);
        comment.setAuthorId(req.getAuthorId());
        comment.setCommentText(req.getCommentText());
        comment.setCreatedAt(Instant.now());
        CommunityWallComment saved = commentRepository.save(comment);

        // Increment denormalized counter on the post
        incrementCounter(postId, "commentCount", +1);
        return saved;
    }

    public List<CommunityWallComment> getComments(String postId) {
        return commentRepository.findByPostIdOrderByCreatedAtAsc(postId);
    }

    // ── Internal ──────────────────────────────────────────────────────────────

    private void incrementCounter(String postId, String field, int delta) {
        mongoTemplate.updateFirst(
                Query.query(Criteria.where("_id").is(postId)),
                new Update().inc(field, delta),
                CommunityWallPost.class);
    }
}

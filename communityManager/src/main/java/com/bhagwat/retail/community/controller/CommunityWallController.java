package com.bhagwat.retail.community.controller;

import com.bhagwat.retail.community.dto.AddCommentRequest;
import com.bhagwat.retail.community.dto.CreateWallPostRequest;
import com.bhagwat.retail.community.dto.VoteRequest;
import com.bhagwat.retail.community.entity.CommunityWallComment;
import com.bhagwat.retail.community.entity.CommunityWallPost;
import com.bhagwat.retail.community.service.CommunityWallService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

/**
 * Community Wall — Facebook-style product review feed.
 *
 * Posts, votes, and comments all expire automatically after 90 days
 * (MongoDB TTL index on createdAt).
 *
 * Endpoints:
 *   POST   /api/community-wall/posts                       — create a product review post
 *   GET    /api/community-wall/posts/{communityId}/feed    — paginated feed (cursor-based)
 *   POST   /api/community-wall/posts/{postId}/vote         — upvote / downvote
 *   POST   /api/community-wall/posts/{postId}/comments     — add comment
 *   GET    /api/community-wall/posts/{postId}/comments     — list comments
 */
@RestController
@RequestMapping("/api/community-wall")
@RequiredArgsConstructor
public class CommunityWallController {

    private final CommunityWallService wallService;

    /**
     * Create a product review post on the community wall.
     * POST /api/community-wall/posts
     */
    @PostMapping("/posts")
    public ResponseEntity<CommunityWallPost> createPost(
            @Valid @RequestBody CreateWallPostRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(wallService.createPost(req));
    }

    /**
     * Get community wall feed (newest first, cursor-based).
     *
     * Pass ?before=<ISO-timestamp>&pageSize=20 to load the next page.
     * Omit 'before' to load the first page.
     *
     * GET /api/community-wall/posts/{communityId}/feed?before=2025-01-01T00:00:00Z&pageSize=20
     */
    @GetMapping("/posts/{communityId}/feed")
    public ResponseEntity<List<CommunityWallPost>> getCommunityFeed(
            @PathVariable String communityId,
            @RequestParam(required = false) String before,
            @RequestParam(defaultValue = "20") int pageSize) {
        Instant cursor = (before != null) ? Instant.parse(before) : null;
        return ResponseEntity.ok(wallService.getCommunityFeed(communityId, cursor, pageSize));
    }

    /**
     * Upvote or downvote a post.
     * Duplicate votes of the same type are no-ops; switching direction
     * atomically adjusts both counters.
     *
     * POST /api/community-wall/posts/{postId}/vote
     * Body: { "userId": "...", "voteType": "UPVOTE" | "DOWNVOTE" }
     */
    @PostMapping("/posts/{postId}/vote")
    public ResponseEntity<String> vote(
            @PathVariable String postId,
            @Valid @RequestBody VoteRequest req) {
        return ResponseEntity.ok(wallService.vote(postId, req));
    }

    /**
     * Add a comment to a wall post.
     * POST /api/community-wall/posts/{postId}/comments
     */
    @PostMapping("/posts/{postId}/comments")
    public ResponseEntity<CommunityWallComment> addComment(
            @PathVariable String postId,
            @Valid @RequestBody AddCommentRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(wallService.addComment(postId, req));
    }

    /**
     * Get all comments for a post (chronological order).
     * GET /api/community-wall/posts/{postId}/comments
     */
    @GetMapping("/posts/{postId}/comments")
    public ResponseEntity<List<CommunityWallComment>> getComments(
            @PathVariable String postId) {
        return ResponseEntity.ok(wallService.getComments(postId));
    }
}

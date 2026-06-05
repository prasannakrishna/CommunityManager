package com.bhagwat.retail.community.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Flagged communities where AI detected keyword mismatch with interest category.
 * Ops/admin reviews and either approves or asks community creator to fix keywords.
 */
@Entity
@Table(name = "community_needs_attention")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CommunityNeedsAttention {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "community_id", nullable = false)
    private String communityId;

    @Column(name = "community_name")
    private String communityName;

    @Column(name = "interest_category")
    private String interestCategory;

    @Column(name = "keywords", columnDefinition = "TEXT")
    private String keywords;

    @Column(name = "mismatched_keywords", columnDefinition = "TEXT")
    private String mismatchedKeywords;

    @Column(name = "suggested_keywords", columnDefinition = "TEXT")
    private String suggestedKeywords;

    @Column(name = "confidence")
    private Double confidence;

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    /** PENDING, APPROVED, REJECTED, FIXED */
    @Column(name = "status", length = 20)
    @Builder.Default
    private String status = "PENDING";

    @Column(name = "reviewed_by")
    private String reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}

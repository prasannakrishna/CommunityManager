package com.bhagwat.retail.community.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

/**
 * Tracks the approval of a specific product in a community.
 *
 * A product enters a community through:
 * 1. KEYWORD_SUGGESTED — auto-suggested via keyword match (needs approval)
 * 2. SELLER_APPLIED — seller applied to sell this product (needs approval)
 * 3. MODERATOR_ADDED — moderator directly added it
 *
 * Lifecycle:
 *   SUGGESTED → UNDER_REVIEW → APPROVED / REJECTED
 *   APPLIED   → UNDER_REVIEW → APPROVED / REJECTED
 *   APPROVED  → ACTIVE (has subscriptions) → SUSPENDED / REMOVED
 */
@Entity
@Table(name = "community_product_approvals",
        uniqueConstraints = @UniqueConstraint(columnNames = {"community_id", "product_id", "seller_id"}),
        indexes = {
                @Index(name = "idx_cpa_community", columnList = "community_id, status"),
                @Index(name = "idx_cpa_seller", columnList = "seller_id")
        })
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CommunityProductApproval {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long approvalId;

    @Column(name = "community_id", nullable = false)
    private String communityId;

    @Column(name = "product_id", nullable = false)
    private String productId;

    @Column(name = "seller_id", nullable = false)
    private String sellerId;

    @Column(name = "product_name")
    private String productName;

    @Column(name = "seller_name")
    private String sellerName;

    /** How this product was introduced */
    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false)
    private ApprovalSource source;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    @Builder.Default
    private ApprovalStatus status = ApprovalStatus.SUGGESTED;

    /** Number of keywords matching between product and community */
    @Column(name = "keyword_match_count")
    private Integer keywordMatchCount;

    /** Which keywords matched */
    @Column(name = "matching_keywords")
    private String matchingKeywords;

    /** Moderator notes on why approved/rejected */
    @Column(name = "review_notes", columnDefinition = "TEXT")
    private String reviewNotes;

    @Column(name = "reviewed_by")
    private String reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    public enum ApprovalSource {
        KEYWORD_SUGGESTED,   // auto-discovered via keyword overlap
        SELLER_APPLIED,      // seller applied to sell here
        MODERATOR_ADDED      // moderator directly added
    }

    public enum ApprovalStatus {
        SUGGESTED,       // auto-suggested, pending review
        UNDER_REVIEW,    // moderator is reviewing
        APPROVED,        // approved for the community
        ACTIVE,          // approved + has active subscriptions
        REJECTED,        // moderator rejected
        SUSPENDED,       // temporarily removed
        REMOVED          // permanently removed
    }
}

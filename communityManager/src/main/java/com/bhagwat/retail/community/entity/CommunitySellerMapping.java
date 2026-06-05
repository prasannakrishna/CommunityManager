package com.bhagwat.retail.community.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

/**
 * Links a seller to a community.
 * A seller is in a community when they have approved products there.
 *
 * Lifecycle:
 *   APPLIED   → seller requested to join
 *   APPROVED  → moderator accepted
 *   ACTIVE    → has at least 1 approved product with active subscriptions
 *   SUSPENDED → temporarily blocked by moderator
 *   REJECTED  → moderator rejected application
 */
@Entity
@Table(name = "community_seller_mappings",
        uniqueConstraints = @UniqueConstraint(columnNames = {"community_id", "seller_id"}),
        indexes = @Index(name = "idx_cs_seller", columnList = "seller_id"))
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CommunitySellerMapping {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "community_id", nullable = false)
    private String communityId;

    @Column(name = "seller_id", nullable = false)
    private String sellerId;

    @Column(name = "seller_name")
    private String sellerName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    @Builder.Default
    private SellerStatus status = SellerStatus.APPLIED;

    /** Number of approved products in this community */
    @Column(name = "approved_product_count")
    @Builder.Default
    private Integer approvedProductCount = 0;

    /** Number of active subscriptions across all products */
    @Column(name = "total_active_subscriptions")
    @Builder.Default
    private Integer totalActiveSubscriptions = 0;

    /** Average product rating in this community */
    @Column(name = "avg_rating")
    private Double avgRating;

    @Column(name = "applied_at")
    private Instant appliedAt;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "approved_by")
    private String approvedBy;

    @Column(name = "rejection_reason")
    private String rejectionReason;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    public enum SellerStatus {
        APPLIED, APPROVED, ACTIVE, SUSPENDED, REJECTED
    }
}

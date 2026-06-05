package com.bhagwat.retail.community.entity;

import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

@Entity
@Table(name = "community_product_mappings")
@EntityListeners(AuditingEntityListener.class)
public class CommunityProductMapping {

    @EmbeddedId
    private CommunityProductId id;

    @Column(name = "current_weight")
    private Double currentWeight;

    @Column(name = "active_subscription_count")
    private Integer activeSubscriptionCount;

    @Column(name = "total_subscribed_quantity")
    private Integer totalSubscribedQuantity;

    @Column(name = "avg_rating")
    private Double avgRating;

    @Column(name = "positive_feedback_count")
    private Integer positiveFeedbackCount;

    @Column(name = "total_feedback_count")
    private Integer totalFeedbackCount;

    @Column(name = "keyword_overlap_count")
    private Integer keywordOverlapCount;

    @Column(name = "total_product_keywords")
    private Integer totalProductKeywords;

    @Column(name = "subscription_score")
    private Double subscriptionScore;

    @Column(name = "feedback_score")
    private Double feedbackScore;

    @Column(name = "keyword_score")
    private Double keywordScore;

    /** Weighted contributions — what each factor contributed to the final score */
    @Column(name = "keyword_contribution")
    private Double keywordContribution;      // out of max 40

    @Column(name = "subscription_contribution")
    private Double subscriptionContribution; // out of max 30

    @Column(name = "rating_contribution")
    private Double ratingContribution;       // out of max 30

    @CreatedDate
    @Column(name = "created_date", nullable = false, updatable = false)
    private Instant createdDate;

    @LastModifiedDate
    @Column(name = "last_computed_at")
    private Instant lastComputedAt;

    public CommunityProductMapping() {}

    public CommunityProductMapping(CommunityProductId id, Double currentWeight) {
        this.id = id;
        this.currentWeight = currentWeight;
    }

    public CommunityProductId getId() { return id; }
    public void setId(CommunityProductId id) { this.id = id; }
    public Double getCurrentWeight() { return currentWeight; }
    public void setCurrentWeight(Double w) { this.currentWeight = w; }
    public Integer getActiveSubscriptionCount() { return activeSubscriptionCount; }
    public void setActiveSubscriptionCount(Integer c) { this.activeSubscriptionCount = c; }
    public Integer getTotalSubscribedQuantity() { return totalSubscribedQuantity; }
    public void setTotalSubscribedQuantity(Integer q) { this.totalSubscribedQuantity = q; }
    public Double getAvgRating() { return avgRating; }
    public void setAvgRating(Double r) { this.avgRating = r; }
    public Integer getPositiveFeedbackCount() { return positiveFeedbackCount; }
    public void setPositiveFeedbackCount(Integer c) { this.positiveFeedbackCount = c; }
    public Integer getTotalFeedbackCount() { return totalFeedbackCount; }
    public void setTotalFeedbackCount(Integer c) { this.totalFeedbackCount = c; }
    public Integer getKeywordOverlapCount() { return keywordOverlapCount; }
    public void setKeywordOverlapCount(Integer c) { this.keywordOverlapCount = c; }
    public Integer getTotalProductKeywords() { return totalProductKeywords; }
    public void setTotalProductKeywords(Integer c) { this.totalProductKeywords = c; }
    public Double getSubscriptionScore() { return subscriptionScore; }
    public Double getFeedbackScore() { return feedbackScore; }
    public Double getKeywordScore() { return keywordScore; }
    public Instant getCreatedDate() { return createdDate; }
    public Instant getLastComputedAt() { return lastComputedAt; }

    /**
     * Promoted/featured flag — products with score >= 25 get premium placement.
     * ALL mapped products (1+ keyword match) are visible, but qualified ones rank higher.
     */
    @Column(name = "is_qualified")
    private Boolean qualified;

    /** Is this product mapped to the community? (1+ keyword match = always true) */
    @Column(name = "is_mapped")
    private Boolean mapped;

    /**
     * Recompute score: 40% keyword match + 30% active subscriptions + 30% rating.
     *
     * Every product with 1+ keyword match is in the mapping.
     * Score determines RANKING, not entry.
     * Products with more keywords, more subscriptions, better ratings rank higher.
     *
     * Example:
     *   Product A: 1/3 keywords match, 1 subscription, no rating
     *     kwScore = 33.3, subScore = 2, fbScore = 0
     *     total = 0.40*33.3 + 0.30*2 + 0.30*0 = 13.9
     *
     *   Product B: 2/3 keywords match, 0 subscriptions, no rating
     *     kwScore = 66.7, subScore = 0, fbScore = 0
     *     total = 0.40*66.7 + 0.30*0 + 0.30*0 = 26.7
     *
     *   Product A gets 1 subscription → score becomes 14.5
     *   Product A gets 4.5 rating → score becomes 14.5 + 0.30*90 = 41.5
     *   Now Product A ranks ABOVE Product B despite fewer keyword matches
     */
    public void recomputeScore() {
        double kwScore = (keywordOverlapCount != null && totalProductKeywords != null && totalProductKeywords > 0)
                ? ((double) keywordOverlapCount / totalProductKeywords) * 100 : 0;
        double subScore = activeSubscriptionCount != null ? Math.min(activeSubscriptionCount, 50) * 2 : 0;
        double fbScore = avgRating != null ? (avgRating / 5.0) * 100 : 0;
        this.keywordScore = kwScore;
        this.subscriptionScore = subScore;
        this.feedbackScore = fbScore;
        this.keywordContribution = 0.40 * kwScore;       // out of max 40
        this.subscriptionContribution = 0.30 * subScore;  // out of max 30
        this.ratingContribution = 0.30 * fbScore;          // out of max 30
        this.currentWeight = this.keywordContribution + this.subscriptionContribution + this.ratingContribution;
        this.qualified = this.currentWeight >= 25.0;
        this.mapped = keywordOverlapCount != null && keywordOverlapCount >= 1;
    }

    public Double getKeywordContribution() { return keywordContribution; }
    public Double getSubscriptionContribution() { return subscriptionContribution; }
    public Double getRatingContribution() { return ratingContribution; }

    public Boolean isQualified() { return qualified != null && qualified; }
    public Boolean isMapped() { return mapped != null && mapped; }
}

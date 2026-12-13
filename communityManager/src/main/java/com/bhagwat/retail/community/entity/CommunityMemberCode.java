package com.bhagwat.retail.community.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * The code ledger: one row per (community, customer) that has ever joined. The row is written once, when the customer first joins, and is never changed or deleted, so a customer who
 * leaves and rejoins gets the same code back and a code is never given to anybody else. {@code seq} is the per-community sequence number (1, 2, 3 ...); the code is "M" + seq, zero-padded to 4 digits
 * (M0042; more than 9999 members continue as M10000, so the code stays unique).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "community_member_code", uniqueConstraints = {
        @UniqueConstraint(name = "uq_member_code_customer", columnNames = {"community_id", "customer_id"}),
        @UniqueConstraint(name = "uq_member_code_seq", columnNames = {"community_id", "seq"}),
        @UniqueConstraint(name = "uq_member_code_code", columnNames = {"community_id", "member_code"})})
public class CommunityMemberCode {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "community_id", nullable = false)
    private Long communityId;
    @Column(name = "customer_id", nullable = false)
    private UUID customerId;
    @Column(name = "seq", nullable = false)
    private Integer seq;
    @Column(name = "member_code", nullable = false, length = 16)
    private String memberCode;
    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt;
}

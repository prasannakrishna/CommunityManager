package com.bhagwat.retail.community.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "customer_community_mapping", uniqueConstraints = @UniqueConstraint(name = "uq_mapping_member_code", columnNames = {"community_id", "member_code"}))
public class CustomerCommunityMapping {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JoinColumn(name = "customer_id", nullable = false)
    private UUID customerId;

    @ManyToOne
    @JoinColumn(name = "community_id", nullable = false)
    private Community community;

    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    private Role role;

    @CreatedDate
    @Column(name = "joined_date", nullable = false, updatable = false)
    private Instant joinedDate;

    /** Opaque per-community member code (M0042), assigned once when the customer first joins (see {@link CommunityMemberCode}); never the customer's name, phone or id. */
    @Column(name = "member_code", length = 16)
    private String memberCode;

    public enum Role {
        MEMBER,
        MODERATOR
    }
}

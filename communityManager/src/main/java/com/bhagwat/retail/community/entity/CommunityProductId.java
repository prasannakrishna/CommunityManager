package com.bhagwat.retail.community.entity;

import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class CommunityProductId implements Serializable {

    private String communityId;
    private String productId;

    // Default constructor is required by JPA
    public CommunityProductId() {
    }

    public CommunityProductId(String communityId, String productId) {
        this.communityId = communityId;
        this.productId = productId;
    }

    public String getCommunityId() {
        return communityId;
    }

    public String getProductId() {
        return productId;
    }

    // Must implement equals() and hashCode() for a composite key
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CommunityProductId that = (CommunityProductId) o;
        return communityId.equals(that.communityId) && productId.equals(that.productId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(communityId, productId);
    }
}